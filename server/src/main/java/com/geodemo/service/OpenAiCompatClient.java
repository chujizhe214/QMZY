package com.geodemo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.geodemo.config.EngineProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 国内主流引擎的 API 基本都提供了 OpenAI 兼容端点，因此采集侧只需要一份实现，
 * 差异全部收敛到 EngineProperties 的 base-url / model / path 上。
 */
@Component
public class OpenAiCompatClient {

    private final ObjectMapper mapper = new ObjectMapper();

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public ProbeResult chat(EngineProperties.Engine engine, String prompt) {
        long start = System.currentTimeMillis();
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("model", engine.getModel());
            body.put("stream", false);
            body.put("temperature", 0.7);

            ArrayNode messages = body.putArray("messages");
            ObjectNode user = messages.addObject();
            user.put("role", "user");
            user.put("content", prompt);

            if (engine.isSearch()) {
                body.put("enable_search", true);
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(engine.endpoint()))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("Authorization", "Bearer " + engine.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = http.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            int elapsed = (int) (System.currentTimeMillis() - start);

            if (response.statusCode() != 200) {
                return ProbeResult.failed(
                        "HTTP " + response.statusCode() + " " + truncate(response.body(), 240), elapsed);
            }

            JsonNode root = mapper.readTree(response.body());
            ProbeResult result = new ProbeResult();
            result.latencyMs = elapsed;

            JsonNode choices = root.path("choices");
            if (choices.isArray() && choices.size() > 0) {
                result.answer = choices.get(0).path("message").path("content").asText("");
            }
            if (result.answer == null || result.answer.isBlank()) {
                return ProbeResult.failed("引擎返回空回答", elapsed);
            }

            JsonNode usage = root.path("usage");
            result.tokensIn = usage.path("prompt_tokens").asInt(0);
            result.tokensOut = usage.path("completion_tokens").asInt(0);

            // 通义千问开启 enable_search 后会带回联网检索结果，这是最可靠的引用源
            JsonNode searchResults = root.path("search_info").path("search_results");
            if (searchResults.isArray()) {
                int idx = 1;
                for (JsonNode item : searchResults) {
                    ProbeResult.Draft draft = new ProbeResult.Draft();
                    draft.url = item.path("url").asText("");
                    draft.title = item.path("title").asText("");
                    draft.snippet = item.path("snippet").asText(item.path("content").asText(""));
                    draft.position = idx++;
                    if (!draft.url.isBlank()) {
                        result.builtinCitations.add(draft);
                    }
                }
            }

            return result;
        } catch (Exception e) {
            return ProbeResult.failed(
                    e.getClass().getSimpleName() + ": " + e.getMessage(),
                    (int) (System.currentTimeMillis() - start));
        }
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }
}

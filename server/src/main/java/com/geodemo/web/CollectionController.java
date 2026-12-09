package com.geodemo.web;

import com.geodemo.config.EngineKeyStore;
import com.geodemo.config.EngineProperties;
import com.geodemo.domain.Citation;
import com.geodemo.domain.PromptResponse;
import com.geodemo.repo.CitationRepository;
import com.geodemo.repo.PromptResponseRepository;
import com.geodemo.service.CollectionService;
import com.geodemo.service.MetricsService;
import com.geodemo.service.OpenAiCompatClient;
import com.geodemo.service.ProbeResult;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 真实数据的入口：触发采集、查询派生指标、回看原始回答与引用源。
 */
@RestController
@RequestMapping("/api")
public class CollectionController {

    private final CollectionService collection;
    private final MetricsService metricsService;
    private final PromptResponseRepository responses;
    private final CitationRepository citations;
    private final EngineProperties engineProperties;
    private final EngineKeyStore keyStore;
    private final OpenAiCompatClient client;
    private final WorkspaceAccess access;

    public CollectionController(CollectionService collection, MetricsService metricsService,
                                PromptResponseRepository responses, CitationRepository citations,
                                EngineProperties engineProperties, EngineKeyStore keyStore,
                                OpenAiCompatClient client, WorkspaceAccess access) {
        this.collection = collection;
        this.metricsService = metricsService;
        this.responses = responses;
        this.citations = citations;
        this.engineProperties = engineProperties;
        this.keyStore = keyStore;
        this.client = client;
        this.access = access;
    }

    /** 触发一次真实采集 */
    @PostMapping("/collect")
    public Map<String, Object> collect(@RequestBody CollectRequest request) {
        var account = access.requireBrand(request.brandId);
        return collection.collect(request.brandId, account.id,
                request.questionIds, request.engines, request.limit);
    }

    /**
     * 用当前解析规则重新分析已入库的原始回答（不重新调用引擎）。
     * 解析算法修正后，用这个接口让历史数据的提及/位次/情感对齐新口径。
     */
    @PostMapping("/reindex")
    public Map<String, Object> reindex(@RequestBody CollectRequest request) {
        access.requireBrand(request.brandId);
        return collection.reindex(request.brandId);
    }

    /** 派生指标，支持时间窗口与引擎维度 */
    @GetMapping("/metrics")
    public Map<String, Object> metrics(@RequestParam Long brandId,
                                       @RequestParam(defaultValue = "30") int days,
                                       @RequestParam(required = false) String engine) {
        access.requireBrand(brandId);
        return metricsService.snapshot(brandId, days, engine);
    }

    /** 原始回答列表，用于溯源回放 */
    @GetMapping("/responses")
    public Map<String, Object> responses(@RequestParam Long brandId,
                                         @RequestParam(required = false) Long questionId,
                                         @RequestParam(required = false) String engine,
                                         @RequestParam(defaultValue = "20") int limit) {
        access.requireBrand(brandId);
        List<PromptResponse> list = questionId == null
                ? responses.findTop200ByBrandIdOrderByCollectedAtDesc(brandId)
                : responses.findByBrandIdAndQuestionIdOrderByCollectedAtDesc(brandId, questionId, PageRequest.of(0, 100));
        List<Map<String, Object>> out = new ArrayList<>();
        int max = Math.max(1, Math.min(limit, 100));
        for (PromptResponse response : list) {
            if (engine != null && !engine.isBlank() && !engine.equals(response.engine)) {
                continue;
            }
            if (out.size() >= max) {
                break;
            }
            List<Map<String, Object>> refs = new ArrayList<>();
            for (Citation citation : citations.findByResponseId(response.id)) {
                Map<String, Object> ref = new LinkedHashMap<>();
                ref.put("url", citation.url);
                ref.put("domain", citation.domain);
                ref.put("channelType", citation.channelType);
                ref.put("title", citation.title);
                refs.add(ref);
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", response.id);
            item.put("questionId", response.questionId);
            item.put("engine", response.engine);
            item.put("model", response.model);
            item.put("question", response.promptText);
            item.put("answer", response.rawAnswer);
            item.put("mentioned", response.mentioned());
            item.put("rank", response.mentionRank);
            item.put("sentiment", response.sentiment);
            item.put("evidence", response.evidence);
            item.put("latencyMs", response.latencyMs);
            item.put("tokensIn", response.tokensIn);
            item.put("tokensOut", response.tokensOut);
            item.put("error", response.errorMessage);
            item.put("collectedAt", response.collectedAt);
            item.put("demoSeed", response.demoSeed);
            item.put("citations", refs);
            out.add(item);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("total", list.size());
        body.put("items", out);
        return body;
    }

    /** 引用源明细与渠道聚合 */
    @GetMapping("/citations")
    public Map<String, Object> citationList(@RequestParam Long brandId,
                                            @RequestParam(required = false) String engine,
                                            @RequestParam(defaultValue = "30") int days) {
        access.requireBrand(brandId);
        java.time.Instant from = java.time.Instant.now().minus(days, java.time.temporal.ChronoUnit.DAYS);
        List<Citation> list = citations.findByBrandIdAndCollectedAtAfter(brandId, from);
        if (engine != null && !engine.isBlank()) {
            list = list.stream().filter(c -> engine.equals(c.engine)).toList();
        }

        Map<String, Integer> byDomain = new LinkedHashMap<>();
        for (Citation citation : list) {
            byDomain.merge(citation.domain == null ? "未知" : citation.domain, 1, Integer::sum);
        }
        List<Map<String, Object>> domains = new ArrayList<>();
        byDomain.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(20)
                .forEach(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("domain", e.getKey());
                    m.put("count", e.getValue());
                    domains.add(m);
                });

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("total", list.size());
        body.put("domains", domains);
        return body;
    }

    /**
     * 清除演示种子数据（只删 demoSeed=true 的记录，真实采集数据不受影响）。
     * 演示结束后可据此把库恢复到干净状态。
     */
    @DeleteMapping("/demo-samples")
    @Transactional
    public Map<String, Object> clearDemoSamples(@RequestParam Long brandId,
                                               @RequestParam(defaultValue = "false") boolean confirmed) {
        access.requireBrand(brandId);
        if (!confirmed) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请先确认清除当前品牌的演示样本");
        }
        List<PromptResponse> seeds = responses.findByBrandIdAndDemoSeedTrue(brandId);
        List<Citation> citationSeeds = new ArrayList<>();
        for (PromptResponse seed : seeds) {
            citationSeeds.addAll(citations.findByResponseId(seed.id));
        }
        citations.deleteAll(citationSeeds);
        responses.deleteAll(seeds);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("clearedResponses", seeds.size());
        body.put("clearedCitations", citationSeeds.size());
        return body;
    }

    /** 引擎配置状态，前端据此提示哪些引擎可用 */
    @GetMapping("/engines")
    public List<Map<String, Object>> engines() {
        List<Map<String, Object>> out = new ArrayList<>();
        if (engineProperties.getEngines() == null) {
            return out;
        }
        engineProperties.getEngines().forEach((id, engine) -> {
            boolean fromConfig = engine.getApiKey() != null && !engine.getApiKey().isBlank();
            EngineProperties.Engine resolved = keyStore.apply(id, engine);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("name", engine.getName() == null ? id : engine.getName());
            m.put("model", engine.getModel());
            m.put("configured", resolved != null && resolved.usable());
            m.put("search", engine.isSearch());
            m.put("baseUrl", engine.getBaseUrl());
            // 只回传掩码，前端永远拿不到明文
            m.put("keySource", fromConfig ? "config" : (keyStore.has(id) ? "local" : null));
            m.put("masked", fromConfig ? mask(engine.getApiKey()) : keyStore.masked(id));
            out.add(m);
        });
        return out;
    }

    /**
     * 录入密钥。请求体一经落库即丢弃，响应里只有掩码。
     */
    @PostMapping("/engines/{id}/key")
    public Map<String, Object> saveKey(@PathVariable String id, @RequestBody KeyRequest request) {
        requireEngine(id);
        keyStore.put(id, request == null ? null : request.apiKey);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("configured", true);
        m.put("masked", keyStore.masked(id));
        m.put("keySource", "local");
        return m;
    }

    /** 清除本机保存的密钥，不影响环境变量配置 */
    @DeleteMapping("/engines/{id}/key")
    public Map<String, Object> clearKey(@PathVariable String id) {
        requireEngine(id);
        keyStore.remove(id);
        EngineProperties.Engine engine = engineProperties.getEngines().get(id);
        boolean fromConfig = engine != null && engine.getApiKey() != null && !engine.getApiKey().isBlank();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("configured", fromConfig);
        m.put("masked", fromConfig ? mask(engine.getApiKey()) : null);
        m.put("keySource", fromConfig ? "config" : null);
        return m;
    }

    /**
     * 用当前密钥发一次最小请求，确认真的能连通。不落库、不计入指标。
     */
    @PostMapping("/engines/{id}/verify")
    public Map<String, Object> verify(@PathVariable String id) {
        requireEngine(id);
        EngineProperties.Engine resolved = keyStore.apply(id, engineProperties.getEngines().get(id));
        if (resolved == null || !resolved.usable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "该引擎还没有可用的 API Key");
        }
        ProbeResult result = client.chat(resolved, "请只回复四个字：连接正常");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("ok", result.ok());
        m.put("latencyMs", result.latencyMs);
        m.put("reply", result.ok() ? truncate(result.answer, 60) : null);
        m.put("error", result.ok() ? null : truncate(result.error, 240));
        return m;
    }

    private void requireEngine(String id) {
        if (engineProperties.getEngines() == null || !engineProperties.getEngines().containsKey(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "未知引擎：" + id);
        }
    }

    private static String mask(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        if (key.length() <= 10) {
            return "****";
        }
        String head = key.startsWith("sk-") ? "sk-" : key.substring(0, 3);
        return head + "****" + key.substring(key.length() - 4);
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }

    public static class KeyRequest {
        public String apiKey;
    }

    public static class CollectRequest {
        public Long brandId;
        public List<Long> questionIds;
        public List<String> engines;
        public Integer limit;
    }
}

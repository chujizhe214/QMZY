package com.geodemo.web;

import com.geodemo.domain.Brand;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.QuestionRepository;
import com.geodemo.service.MetricsService;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 总览指标全部由 prompt_response 中的真实回答聚合而来。
 * 换时间窗口、换引擎都会得到不同结果；没有采集数据时如实返回 0 与空列表。
 */
@RestController
@RequestMapping("/api")
public class OverviewController {

    private final BrandRepository brands;
    private final QuestionRepository questions;
    private final MetricsService metricsService;
    private final WorkspaceAccess access;

    public OverviewController(BrandRepository brands, QuestionRepository questions,
                              MetricsService metricsService, WorkspaceAccess access) {
        this.brands = brands;
        this.questions = questions;
        this.metricsService = metricsService;
        this.access = access;
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> overview(@RequestParam Long brandId,
                                                        @RequestParam(defaultValue = "30") int days,
                                                        @RequestParam(required = false) String engine) {
        access.requireBrand(brandId);
        return brands.findById(brandId).map(brand -> {
            Map<String, Object> snapshot = metricsService.snapshot(brandId, days, engine);
            List<MonitorQuestion> allQuestions = questions.findByBrandIdOrderByIdAsc(brandId);

            double visibility = number(snapshot.get("visibility"));
            double mention = number(snapshot.get("mentionRate"));
            double top3 = number(snapshot.get("top3Rate"));
            double health = number(snapshot.get("health"));

            List<Map<String, Object>> metrics = List.of(
                    metric("visibility", "AI 可见性", visibility, "分", number(snapshot.get("visibilityDelta"))),
                    metric("mention", "品牌提及率", mention, "%", number(snapshot.get("mentionDelta"))),
                    metric("top3", "TOP3 推荐率", top3, "%", number(snapshot.get("top3Delta"))),
                    metric("health", "口碑健康度", health, "分", number(snapshot.get("healthDelta")))
            );

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("brand", brand);
            body.put("questionCount", allQuestions.size());
            body.put("metrics", metrics);
            body.put("engines", enginesOf(snapshot));
            body.put("competitors", competitorsOf(snapshot));
            body.put("trend", trendOf(snapshot));
            body.put("trendPoints", snapshot.get("trend"));
            body.put("channels", snapshot.get("channels"));
            body.put("shareOfVoice", snapshot.get("shareOfVoice"));
            body.put("sentiment", snapshot.get("sentiment"));
            body.put("days", days);
            body.put("engine", engine == null ? "" : engine);
            body.put("sampleSize", snapshot.get("sampleSize"));
            body.put("seedSample", snapshot.get("seedSample"));
            body.put("realSample", snapshot.get("realSample"));
            body.put("previousSampleSize", snapshot.get("previousSampleSize"));
            body.put("hasComparison", snapshot.get("hasComparison"));
            body.put("hasRealData", number(snapshot.get("sampleSize")) > 0);
            return ResponseEntity.ok(body);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> enginesOf(Map<String, Object> snapshot) {
        List<Map<String, Object>> out = new ArrayList<>();
        Object raw = snapshot.get("engines");
        if (!(raw instanceof List<?> list)) {
            return out;
        }
        for (Object item : list) {
            Map<String, Object> source = (Map<String, Object>) item;
            String name = String.valueOf(source.get("name"));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", name);
            m.put("code", name.toLowerCase());
            m.put("logo", name.isEmpty() ? "?" : name.substring(0, 1));
            m.put("score", source.get("visibility"));
            m.put("mentionRate", source.get("mentionRate"));
            m.put("top3Rate", source.get("top3Rate"));
            m.put("sampleSize", source.get("sampleSize"));
            out.add(m);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> competitorsOf(Map<String, Object> snapshot) {
        List<Map<String, Object>> out = new ArrayList<>();
        Object raw = snapshot.get("shareOfVoice");
        if (!(raw instanceof Map<?, ?> sov)) {
            return out;
        }
        Object items = sov.get("items");
        if (!(items instanceof List<?> list)) {
            return out;
        }
        int rank = 1;
        for (Object item : list) {
            Map<String, Object> source = (Map<String, Object>) item;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rank", rank++);
            m.put("name", source.get("name"));
            m.put("visibility", source.get("share"));
            m.put("mention", source.get("mentions"));
            m.put("top3", 0);
            m.put("delta", 0);
            m.put("self", source.get("self"));
            m.put("hasData", number(source.get("mentions")) > 0);
            out.add(m);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<Double> trendOf(Map<String, Object> snapshot) {
        List<Double> out = new ArrayList<>();
        Object raw = snapshot.get("trend");
        if (!(raw instanceof List<?> list)) {
            return out;
        }
        for (Object item : list) {
            Map<String, Object> point = (Map<String, Object>) item;
            out.add(number(point.get("mentionRate")));
        }
        return out;
    }

    private double number(Object value) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        return 0;
    }

    private Map<String, Object> metric(String key, String label, double value, String unit, double delta) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        m.put("value", value);
        m.put("unit", unit);
        m.put("delta", delta);
        return m;
    }

    @SuppressWarnings("unused")
    private Brand unusedReference(Brand brand) {
        return brand;
    }
}

package com.geodemo.service;

import com.geodemo.domain.KnowledgeEntry;
import com.geodemo.repo.KnowledgeRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 品牌资料库的分类视图。
 *
 * 条目本身共用 knowledge_entry 表，用 code 前缀区分归属：
 * PRODUCT-* 产品资料、COMPLIANCE-* 合规与禁用词、SOURCE-* 授权来源、
 * ENTITY-* 实体与别名、ASSET-* 素材，其余归入品牌知识库（GEO 方法论）。
 *
 * 这样资料库六个卡片都有真实条目可打开，不再是界面占位。
 */
@Service
public class KnowledgeLibrary {

    /** 分类定义：key、展示名、说明、code 前缀（null 表示「不属于任何专用前缀」的兜底类） */
    private static final List<String[]> CATEGORIES = List.of(
            new String[]{"BRAND", "品牌知识库", "统一维护品牌介绍、产品矩阵与核心话术。", null},
            new String[]{"PRODUCT", "产品资料库", "产品手册、接口形态、计费与规格口径。", "PRODUCT-"},
            new String[]{"COMPLIANCE", "合规与禁用词", "广告禁用词、效果承诺与数据引用规范。", "COMPLIANCE-"},
            new String[]{"SOURCE", "授权来源库", "可引用的事实来源与法规原文。", "SOURCE-"},
            new String[]{"ENTITY", "品牌实体与别名", "品牌简称、产品别名及实体归一规则。", "ENTITY-"},
            new String[]{"ASSET", "素材资产库", "可对外使用的标识、截图与图表规范。", "ASSET-"}
    );

    private final KnowledgeRepository knowledge;

    public KnowledgeLibrary(KnowledgeRepository knowledge) {
        this.knowledge = knowledge;
    }

    public record Item(Long id, String code, String title, String excerpt, String url) { }

    public record Category(String key, String label, String hint, int count, List<Item> items) { }

    public record Library(Long brandId, int total, List<Category> categories) { }

    public Library load(Long brandId) {
        List<KnowledgeEntry> entries = knowledge.findByBrandIdOrderByIdAsc(brandId);
        List<Category> categories = new ArrayList<>();
        int total = 0;
        for (String[] def : CATEGORIES) {
            String prefix = def[3];
            List<Item> items = entries.stream()
                    .filter(entry -> belongs(entry.code, prefix))
                    .map(entry -> new Item(entry.id, entry.code, entry.title, entry.excerpt, entry.sourceUrl))
                    .toList();
            total += items.size();
            categories.add(new Category(def[0], def[1], def[2], items.size(), items));
        }
        return new Library(brandId, total, categories);
    }

    /** 专用前缀只收自己的；兜底类收所有不命中专用前缀的条目 */
    private boolean belongs(String code, String prefix) {
        if (prefix == null) {
            return CATEGORIES.stream().map(def -> def[3]).filter(p -> p != null)
                    .noneMatch(code::startsWith);
        }
        return code != null && code.startsWith(prefix);
    }

    /** 供智能体引用：按 code 取单条（如合规拦截时给出依据） */
    public Map<String, Item> byCode(Long brandId, List<String> codes) {
        Map<String, Item> found = new LinkedHashMap<>();
        List<KnowledgeEntry> entries = knowledge.findByBrandIdOrderByIdAsc(brandId);
        for (String code : codes) {
            entries.stream().filter(entry -> code.equals(entry.code)).findFirst()
                    .ifPresent(entry -> found.put(code,
                            new Item(entry.id, entry.code, entry.title, entry.excerpt, entry.sourceUrl)));
        }
        return found;
    }
}

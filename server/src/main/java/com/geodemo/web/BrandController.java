package com.geodemo.web;

import com.geodemo.domain.Brand;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.QuestionRepository;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 新建品牌工作台。
 *
 * 一个工作台 = 一条 brand（数据空间）+ 一批归属它的监控问题 + 当前账号的 brandIds 授权。
 * 品牌数据隔离靠的正是 brandIds：没挂到账号名下的品牌，任何接口都取不到。
 */
@RestController
@RequestMapping("/api")
public class BrandController {

    /** 头像配色沿用总览与工作台页已有的柔和配色，新工作台不会出现突兀的花色 */
    private static final String[][] PALETTE = {
            {"#e5e9ff", "#5058b9"},
            {"#e1f3ed", "#287a66"},
            {"#fff0df", "#b87532"},
            {"#e8f0fe", "#0b57d0"},
            {"#f3e8ff", "#6a1b9a"},
            {"#fde8e8", "#a8323a"}
    };

    private final BrandRepository brands;
    private final QuestionRepository questions;
    private final WorkspaceAccess access;

    public BrandController(BrandRepository brands, QuestionRepository questions, WorkspaceAccess access) {
        this.brands = brands;
        this.questions = questions;
        this.access = access;
    }

    @PostMapping("/brands")
    @Transactional
    public Brand create(@RequestBody CreateBrandRequest request) {
        String name = request.name() == null ? "" : request.name().strip();
        if (name.isEmpty()) {
            throw bad("请填写品牌名称");
        }
        if (name.length() > 40) {
            throw bad("品牌名称请控制在 40 字以内");
        }
        String industry = request.industry() == null ? "" : request.industry().strip();
        if (industry.length() > 40) {
            throw bad("所属行业请控制在 40 字以内");
        }
        // 同名校验必须挡在入库前：品牌名称是回答里识别提及的依据，重名会让两个工作台的采集结果互相污染
        if (brands.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "已有同名品牌工作台，请换一个名称");
        }
        List<String> texts = normalizeQuestions(request.questions());

        String[] palette = PALETTE[(int) (brands.count() % PALETTE.length)];
        Brand brand = new Brand(name, industry.isEmpty() ? "未填写" : industry,
                name.substring(0, 1), palette[0], palette[1], texts.size(), 0);
        brand.aliases = normalizeAliases(request.aliases());
        brand = brands.save(brand);

        // 竞品只作为「竞争格局」的被比对对象：不挂到账号名下，因此不会出现在工作台切换器里，
        // 也不需要为它准备监控问题。只有品牌声量统计会用到它。
        if (!Boolean.TRUE.equals(request.competitor())) {
            access.attachBrand(brand.id);
        } else {
            return brand;
        }

        if (!texts.isEmpty()) {
            Long brandId = brand.id;
            List<MonitorQuestion> rows = texts.stream().map(text -> {
                MonitorQuestion question = new MonitorQuestion(brandId, text, "自定义", 0, 0, 0, 0);
                // 新工作台没有任何采集记录，先标为待采集，避免监控页显示虚构的排名与提及率
                question.pendingCollection = true;
                return question;
            }).toList();
            questions.saveAll(rows);
        }
        return brand;
    }

    /** 别名用与 CollectionService.aliasesOf 一致的分隔符存，逗号、中文逗号、分号、斜杠都接受 */
    private String normalizeAliases(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Set<String> set = new LinkedHashSet<>();
        for (String alias : raw.split("[,，;；/]")) {
            String trimmed = alias.strip();
            if (!trimmed.isEmpty() && trimmed.length() <= 40) {
                set.add(trimmed);
            }
        }
        return set.isEmpty() ? null : String.join(",", set);
    }

    private List<String> normalizeQuestions(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        Set<String> texts = new LinkedHashSet<>();
        for (String text : raw) {
            if (text == null) {
                continue;
            }
            String stripped = text.strip();
            if (stripped.isEmpty()) {
                continue;
            }
            if (stripped.length() > 250) {
                throw bad("每条监控问题请控制在 250 字以内");
            }
            texts.add(stripped);
        }
        if (texts.size() > 100) {
            throw bad("初始监控问题最多 100 条");
        }
        return new ArrayList<>(texts);
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public record CreateBrandRequest(String name, String industry, String aliases,
                                     List<String> questions, Boolean competitor) { }
}

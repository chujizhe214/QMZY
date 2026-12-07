package com.geodemo.web;

import com.geodemo.domain.Article;
import com.geodemo.domain.Brand;
import com.geodemo.domain.Channel;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.repo.ArticleRepository;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.ChannelRepository;
import com.geodemo.repo.QuestionRepository;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class DataController {
    private final BrandRepository brands;
    private final QuestionRepository questions;
    private final ChannelRepository channels;
    private final ArticleRepository articles;
    private final WorkspaceAccess access;

    public DataController(BrandRepository brands, QuestionRepository questions, ChannelRepository channels,
                          ArticleRepository articles, WorkspaceAccess access) {
        this.brands = brands;
        this.questions = questions;
        this.channels = channels;
        this.articles = articles;
        this.access = access;
    }

    @GetMapping("/bootstrap")
    public Map<String, Object> bootstrap() {
        List<Brand> available = brands();
        return Map.of("brands", available, "channels", channels.findAll());
    }

    @GetMapping("/brands")
    public List<Brand> brands() {
        return brands.findAllById(access.account().brandIds).stream()
                .sorted(Comparator.comparing(brand -> brand.id)).toList();
    }

    @GetMapping("/channels")
    public List<Channel> channels() {
        return channels.findAll();
    }

    @GetMapping("/articles")
    public List<Article> articles(@RequestParam Long brandId) {
        access.requireBrand(brandId);
        return articles.findByBrandIdOrderByIdAsc(brandId);
    }

    @GetMapping("/questions")
    public List<MonitorQuestion> questions(@RequestParam Long brandId) {
        access.requireBrand(brandId);
        return questions.findByBrandIdOrderByIdAsc(brandId);
    }

    @PutMapping("/questions")
    @Transactional
    public Map<String, Object> saveQuestions(@RequestBody SaveQuestionsRequest request) {
        access.requireBrand(request.brandId());
        if (request.texts() == null || request.texts().size() > 100 || request.texts().stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入 1–100 条监控问题");
        }
        Set<String> texts = request.texts().stream().map(String::strip).filter(text -> !text.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (texts.isEmpty() || texts.stream().anyMatch(text -> text.length() > 250)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "至少填写一条问题，每条不超过 250 字");
        }

        brands.findForUpdate(request.brandId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<MonitorQuestion> existing = questions.findByBrandIdOrderByIdAsc(request.brandId());
        Set<String> retained = new LinkedHashSet<>();
        var removed = existing.stream().filter(question -> !texts.contains(question.text) || !retained.add(question.text)).toList();
        questions.deleteAll(removed);
        List<MonitorQuestion> added = texts.stream().filter(text -> !retained.contains(text)).map(text -> {
            var question = new MonitorQuestion(request.brandId(), text, "自定义", 0, 0, 0, 0);
            question.pendingCollection = true;
            return question;
        }).toList();
        questions.saveAll(added);
        return Map.of("saved", texts.size());
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    public record SaveQuestionsRequest(Long brandId, List<String> texts) { }
}

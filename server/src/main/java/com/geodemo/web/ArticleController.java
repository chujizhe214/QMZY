package com.geodemo.web;

import com.geodemo.domain.Article;
import com.geodemo.repo.ArticleRepository;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Objects;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {
    private static final String DRAFT = "草稿";
    private static final String PENDING = "待审核";
    private static final String RETURNED = "已退回";

    private final ArticleRepository articles;
    private final WorkspaceAccess access;

    public ArticleController(ArticleRepository articles, WorkspaceAccess access) {
        this.articles = articles;
        this.access = access;
    }

    public record Create(Long brandId, String title) { }
    public record Update(Long brandId, Long id, String title, String content, String updatedAt) { }
    public record Submit(Long brandId, String updatedAt) { }
    public record Review(Long brandId, Boolean approved, String note, String updatedAt) { }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Article create(@RequestBody Create request) {
        var user = access.requireBrand(request.brandId());
        var article = new Article(request.brandId(), title(request.title()), DRAFT, Instant.now().toString(), "");
        article.contentFormat = "text";
        article.createdBy = user.username;
        return articles.save(article);
    }

    @PutMapping
    @Transactional
    public Article save(@RequestBody Update request) {
        access.requireBrand(request.brandId());
        var article = load(request.id(), request.brandId(), request.updatedAt());
        requireStatus(DRAFT.equals(article.status) || RETURNED.equals(article.status), "当前稿件状态不可编辑");
        article.title = title(request.title());
        article.content = request.content() == null ? "" : request.content().strip();
        if (article.content.length() > 8000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "稿件正文最多 8000 字");
        }
        article.contentFormat = "text";
        touch(article);
        return article;
    }

    @PostMapping("/{id}/submit")
    @Transactional
    public Article submit(@PathVariable Long id, @RequestBody Submit request) {
        access.requireBrand(request.brandId());
        var article = load(id, request.brandId(), request.updatedAt());
        requireStatus(DRAFT.equals(article.status) || RETURNED.equals(article.status), "只有草稿或退回稿件可以送审");
        requireStatus(article.content != null && !article.content.isBlank(), "请填写并保存正文后送审");
        article.status = PENDING;
        article.submittedAt = Instant.now();
        article.reviewedAt = null;
        article.reviewedBy = null;
        article.reviewNote = null;
        touch(article);
        return article;
    }

    @PostMapping("/{id}/review")
    @Transactional
    public Article review(@PathVariable Long id, @RequestBody Review request) {
        var user = access.requireBrand(request.brandId());
        var article = load(id, request.brandId(), request.updatedAt());
        requireStatus(PENDING.equals(article.status), "只有待审核稿件可以审核");
        String note = request.note() == null ? "" : request.note().strip();
        if (request.approved() == null || note.length() > 500 || (!request.approved() && note.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择审核结果。退回时须填写 1–500 字的说明");
        }
        article.status = request.approved() ? Article.APPROVED : RETURNED;
        article.reviewedBy = user.username;
        article.reviewedAt = Instant.now();
        article.reviewNote = note;
        touch(article);
        return article;
    }

    private Article load(Long id, Long brandId, String updatedAt) {
        var article = articles.findForUpdate(id, brandId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "稿件不存在"));
        requireStatus(updatedAt != null && Objects.equals(article.updatedAt, updatedAt), "稿件已更新，请刷新后重试");
        return article;
    }

    private String title(String value) {
        if (value == null || value.isBlank() || value.strip().length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入 1–150 字的稿件标题");
        }
        return value.strip();
    }

    private void touch(Article article) {
        article.updatedAt = Instant.now().toString();
    }

    private void requireStatus(boolean allowed, String message) {
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }
}

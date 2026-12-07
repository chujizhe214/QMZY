package com.geodemo.web;

import com.geodemo.domain.Article;
import com.geodemo.domain.Channel;
import com.geodemo.domain.PublishOrder;
import com.geodemo.repo.ArticleRepository;
import com.geodemo.repo.ChannelRepository;
import com.geodemo.repo.OrderRepository;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private static final String PENDING = "待处理";
    private static final String REGISTERED = "已登记发布";
    private static final String CANCELLED = "已作废";

    private final OrderRepository orders;
    private final ChannelRepository channels;
    private final ArticleRepository articles;
    private final WorkspaceAccess access;

    public OrderController(OrderRepository orders, ChannelRepository channels, ArticleRepository articles,
                           WorkspaceAccess access) {
        this.orders = orders;
        this.channels = channels;
        this.articles = articles;
        this.access = access;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam Long brandId) {
        access.requireBrand(brandId);
        List<PublishOrder> list = orders.findByBrandIdOrderByIdDesc(brandId);
        long total = list.stream().filter(order -> !CANCELLED.equals(order.status)).mapToLong(order -> order.cost).sum();
        long published = list.stream().filter(order -> REGISTERED.equals(order.status)).count();
        return Map.of("orders", list, "count", list.size(), "totalCost", total, "published", published);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> create(@RequestBody Create request) {
        var user = access.requireBrand(request.brandId());
        if (!Boolean.TRUE.equals(request.confirmed())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请确认稿件和费用后创建工单");
        }
        if (request.articleId() == null || request.channelIds() == null || request.channelIds().isEmpty()
                || request.channelIds().size() > 30 || request.channelIds().stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择稿件和 1–30 个渠道");
        }
        Article article = articles.findForUpdate(request.articleId(), request.brandId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "稿件不存在"));
        if (!Article.APPROVED.equals(article.status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "稿件审核通过后才能创建工单");
        }
        var ids = new LinkedHashSet<>(request.channelIds());
        List<Channel> selected = channels.findAllById(ids);
        if (selected.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "所选渠道有更新，请重新选择");
        }
        if (orders.existsByArticleIdAndChannelIdInAndStatusNot(article.id, ids, CANCELLED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "所选渠道已有此稿件的有效工单");
        }
        List<PublishOrder> created = selected.stream().map(channel -> {
            String code = "PW-" + UUID.randomUUID();
            var order = new PublishOrder(code, article.title, channel.name, PENDING, channel.price);
            order.articleId = article.id;
            order.brandId = article.brandId;
            order.channelId = channel.id;
            order.createdBy = user.username;
            return order;
        }).toList();
        orders.saveAll(created);
        return Map.of("created", created.size(), "totalCost", created.stream().mapToLong(o -> o.cost).sum(), "orders", created);
    }

    @PostMapping("/{id}/resolve")
    @Transactional
    public PublishOrder resolve(@PathVariable Long id, @RequestBody Resolve request) {
        var user = access.requireBrand(request.brandId());
        var order = orders.findForUpdate(id, request.brandId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "工单不存在"));
        if (!PENDING.equals(order.status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该工单已处理，无法再次变更");
        }
        if (!Boolean.TRUE.equals(request.confirmed()) || request.registered() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请确认工单处理结果");
        }
        String note = request.note() == null ? "" : request.note().strip();
        if (note.length() > 500 || (!request.registered() && note.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "作废须填写 1–500 字的原因");
        }
        order.publicationUrl = request.registered() ? publicationUrl(request.url()) : null;
        order.resolutionNote = note;
        order.resolvedAt = LocalDateTime.now();
        order.resolvedBy = user.username;
        order.status = request.registered() ? REGISTERED : CANCELLED;
        return order;
    }

    private String publicationUrl(String raw) {
        if (raw != null && raw.length() <= 2048) {
            try {
                URI uri = URI.create(raw.strip());
                if (uri.getHost() != null && uri.getUserInfo() == null
                        && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                    String ascii = uri.toASCIIString();
                    if (ascii.length() <= 2048) return ascii;
                }
            } catch (IllegalArgumentException ignored) {
                // The validation response below also handles malformed URLs.
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入有效的 HTTP 或 HTTPS 发布链接");
    }

    public record Create(Long brandId, Long articleId, List<Long> channelIds, Boolean confirmed) { }
    public record Resolve(Long brandId, Boolean registered, String url, String note, Boolean confirmed) { }
}

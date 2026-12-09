package com.geodemo.web;

import com.geodemo.service.AgentService;
import com.geodemo.service.KnowledgeLibrary;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agent")
public class AgentController {
    private final AgentService agent;
    private final KnowledgeLibrary library;
    private final WorkspaceAccess access;

    public AgentController(AgentService agent, KnowledgeLibrary library, WorkspaceAccess access) {
        this.agent = agent;
        this.library = library;
        this.access = access;
    }

    @PostMapping("/chat")
    public AgentService.Answer chat(@RequestBody ChatRequest request) {
        return agent.chat(request.brandId(), request.message());
    }

    @GetMapping("/history")
    public List<AgentService.Answer> history(@RequestParam Long brandId) {
        return agent.history(brandId);
    }

    @GetMapping("/knowledge")
    public List<AgentService.Evidence> knowledge(@RequestParam Long brandId) {
        return agent.knowledgeBase(brandId);
    }

    /** 资料库分类视图：六个卡片按分类返回真实条目与计数 */
    @GetMapping("/knowledge/library")
    public KnowledgeLibrary.Library library(@RequestParam Long brandId) {
        access.requireBrand(brandId);
        return library.load(brandId);
    }

    public record ChatRequest(Long brandId, String message) { }
}

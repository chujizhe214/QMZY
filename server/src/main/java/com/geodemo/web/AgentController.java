package com.geodemo.web;

import com.geodemo.service.AgentService;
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

    public AgentController(AgentService agent) {
        this.agent = agent;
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

    public record ChatRequest(Long brandId, String message) { }
}

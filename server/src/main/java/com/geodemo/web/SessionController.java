package com.geodemo.web;

import com.geodemo.domain.WorkspaceAccount;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/session")
public class SessionController {
    private final WorkspaceAccess access;

    public SessionController(WorkspaceAccess access) {
        this.access = access;
    }

    public record Session(String username, String displayName, WorkspaceAccount.Role role) { }

    @GetMapping
    public Session session() {
        WorkspaceAccount account = access.account();
        return new Session(account.username, account.displayName, account.role);
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }
}

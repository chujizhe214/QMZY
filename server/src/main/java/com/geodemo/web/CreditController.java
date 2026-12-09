package com.geodemo.web;

import com.geodemo.service.CreditService;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 当前账号的积分钱包：余额、单价与最近流水。
 * 钱包按账号隔离，不按品牌 —— 一个运营在多个工作台之间共享同一份额度。
 */
@RestController
@RequestMapping("/api")
public class CreditController {

    private final CreditService credits;
    private final WorkspaceAccess access;

    public CreditController(CreditService credits, WorkspaceAccess access) {
        this.credits = credits;
        this.access = access;
    }

    @GetMapping("/credits")
    public Map<String, Object> snapshot() {
        return credits.snapshot(access.account().id);
    }
}

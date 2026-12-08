package com.geodemo.service;

import com.geodemo.domain.WorkspaceAccount;
import com.geodemo.repo.AccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WorkspaceAccess {
    private final AccountRepository accounts;

    public WorkspaceAccess(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public WorkspaceAccount account() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return accounts.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号不可用"));
    }

    public WorkspaceAccount requireBrand(Long brandId) {
        WorkspaceAccount account = account();
        if (brandId == null || !account.brandIds.contains(brandId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "没有该品牌的访问权限");
        }
        return account;
    }

    /**
     * 把新建的品牌工作台挂到当前账号名下。
     * 授权只落在操作者自己的账号上，不会广播给其他账号；撤销时把这个 id 从 brandIds 里移除即可。
     */
    @Transactional
    public WorkspaceAccount attachBrand(Long brandId) {
        WorkspaceAccount account = account();
        account.brandIds.add(brandId);
        return accounts.save(account);
    }
}

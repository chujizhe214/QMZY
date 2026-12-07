package com.geodemo.config;

import com.geodemo.domain.WorkspaceAccount;
import com.geodemo.repo.AccountRepository;
import com.geodemo.repo.BrandRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@Order(20)
@ConditionalOnProperty(name = "geodemo.demo-accounts", havingValue = "true")
public class DemoAccounts implements CommandLineRunner {
    private final AccountRepository accounts;
    private final BrandRepository brands;
    private final PasswordEncoder passwords;
    private final String editorPassword;
    private final String operatorPassword;

    public DemoAccounts(AccountRepository accounts, BrandRepository brands, PasswordEncoder passwords,
                        @Value("${geodemo.demo-editor-password}") String editorPassword,
                        @Value("${geodemo.demo-operator-password}") String operatorPassword) {
        this.accounts = accounts;
        this.brands = brands;
        this.passwords = passwords;
        this.editorPassword = editorPassword;
        this.operatorPassword = operatorPassword;
    }

    @Override
    public void run(String... args) {
        var ids = brands.findAll(Sort.by("id")).stream().limit(2).map(brand -> brand.id).toList();
        if (ids.isEmpty()) {
            return;
        }
        provision("editor", "内容编辑", editorPassword, WorkspaceAccount.Role.EDITOR, Set.of(ids.get(0)));
        provision("operator", "品牌运营", operatorPassword, WorkspaceAccount.Role.OPERATOR, Set.copyOf(ids));
    }

    private void provision(String username, String name, String password, WorkspaceAccount.Role role, Set<Long> ids) {
        accounts.findByUsername(username).ifPresentOrElse(account -> {
            if (!passwords.matches(password, account.passwordHash)) {
                account.passwordHash = passwords.encode(password);
                accounts.save(account);
            }
        }, () -> accounts.save(new WorkspaceAccount(username, name, passwords.encode(password), role, ids)));
    }
}

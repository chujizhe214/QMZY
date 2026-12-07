package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.util.HashSet;
import java.util.Set;

@Entity
public class WorkspaceAccount {
    public enum Role { EDITOR, OPERATOR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true)
    public String username;
    public String displayName;
    public String passwordHash;

    @Enumerated(EnumType.STRING)
    public Role role;

    @ElementCollection(fetch = FetchType.EAGER)
    public Set<Long> brandIds = new HashSet<>();

    protected WorkspaceAccount() { }

    public WorkspaceAccount(String username, String displayName, String passwordHash, Role role, Set<Long> brandIds) {
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.brandIds.addAll(brandIds);
    }
}

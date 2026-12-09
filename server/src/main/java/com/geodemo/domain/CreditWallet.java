package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 账号的积分钱包。一个账号一个钱包，跨品牌共享 ——
 * 采集、诊断等消耗都从这里扣，扣费明细记在 credit_ledger。
 */
@Entity
@Table(name = "credit_wallet")
public class CreditWallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    /** 归属账号；建表时保证唯一，避免同一账号出现两个钱包 */
    @Column(unique = true, nullable = false)
    public Long accountId;

    /** 当前余额，单位：积分 */
    public long balance = 0;

    public Instant updatedAt = Instant.now();
}

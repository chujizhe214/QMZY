package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 积分流水。每一笔扣费与退回都留痕，可核对"钱花在哪了"。
 * delta 为正表示充值/退回，为负表示消耗。
 */
@Entity
@Table(name = "credit_ledger")
public class CreditLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long accountId;

    /** 变动值：负数=消耗，正数=充值或退回 */
    public int delta;

    /** 事由：初始额度 / 真实采集 / 采集失败退回 */
    @Column(length = 40)
    public String reason;

    /** 明细：采集几条问题、几个引擎、哪次采集 */
    @Column(length = 300)
    public String detail;

    /** 记账后余额，便于逐行核对 */
    public long balanceAfter;

    public Instant createdAt = Instant.now();
}

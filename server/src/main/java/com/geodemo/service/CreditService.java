package com.geodemo.service;

import com.geodemo.domain.CreditLedger;
import com.geodemo.domain.CreditWallet;
import com.geodemo.repo.CreditLedgerRepository;
import com.geodemo.repo.CreditWalletRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 积分钱包。规则很简单但要求可核对：
 * - 一次真实采集按「问题数 × 引擎数」计费，每个调用单元 {@value #UNIT_COST} 积分
 * - 采集前预扣，调用失败的单元自动退回，所以"只为自己真正拿到的数据付费"
 * - 每一笔变动都写流水并记录变动后余额，可以逐行对账
 */
@Service
public class CreditService {

    /** 每个「问题 × 引擎」调用单元的单价 */
    public static final int UNIT_COST = 10;

    /** 新账号的初始赠送额度 */
    public static final long INITIAL_BALANCE = 10000;

    private final CreditWalletRepository wallets;
    private final CreditLedgerRepository ledger;

    public CreditService(CreditWalletRepository wallets, CreditLedgerRepository ledger) {
        this.wallets = wallets;
        this.ledger = ledger;
    }

    /**
     * 取钱包；账号第一次访问时按初始额度开通，并写一条"初始额度"流水，
     * 这样余额从第一天起就有来源，而不是凭空出现一个数字。
     */
    @Transactional
    public synchronized CreditWallet wallet(Long accountId) {
        return wallets.findByAccountId(accountId).orElseGet(() -> {
            CreditWallet wallet = new CreditWallet();
            wallet.accountId = accountId;
            wallet.balance = INITIAL_BALANCE;
            wallet.updatedAt = Instant.now();
            CreditWallet saved = wallets.save(wallet);
            writeLedger(accountId, (int) INITIAL_BALANCE, "初始额度",
                    "新账号开通赠送", saved.balance);
            return saved;
        });
    }

    /** 预扣：余额不足直接拒绝，避免调用了一半才发现付不起 */
    @Transactional
    public synchronized void charge(Long accountId, int amount, String reason, String detail) {
        if (amount <= 0) {
            return;
        }
        CreditWallet wallet = wallet(accountId);
        if (wallet.balance < amount) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "积分不足：本次需要 " + amount + " 积分，当前余额 " + wallet.balance + " 积分");
        }
        wallet.balance -= amount;
        wallet.updatedAt = Instant.now();
        wallets.save(wallet);
        writeLedger(accountId, -amount, reason, detail, wallet.balance);
    }

    /** 退回：调用失败的单元不计费 */
    @Transactional
    public synchronized void refund(Long accountId, int amount, String reason, String detail) {
        if (amount <= 0) {
            return;
        }
        CreditWallet wallet = wallet(accountId);
        wallet.balance += amount;
        wallet.updatedAt = Instant.now();
        wallets.save(wallet);
        writeLedger(accountId, amount, reason, detail, wallet.balance);
    }

    /** 余额 + 单价 + 最近流水，一次返回给前端 */
    @Transactional
    public Map<String, Object> snapshot(Long accountId) {
        CreditWallet wallet = wallet(accountId);
        List<Map<String, Object>> items = new ArrayList<>();
        for (CreditLedger row : ledger.findTop30ByAccountIdOrderByIdDesc(accountId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.id);
            item.put("delta", row.delta);
            item.put("reason", row.reason);
            item.put("detail", row.detail);
            item.put("balanceAfter", row.balanceAfter);
            item.put("createdAt", row.createdAt);
            items.add(item);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("balance", wallet.balance);
        body.put("unitCost", UNIT_COST);
        body.put("initialBalance", INITIAL_BALANCE);
        body.put("items", items);
        return body;
    }

    private void writeLedger(Long accountId, int delta, String reason, String detail, long balanceAfter) {
        CreditLedger row = new CreditLedger();
        row.accountId = accountId;
        row.delta = delta;
        row.reason = reason;
        row.detail = detail != null && detail.length() > 300 ? detail.substring(0, 300) : detail;
        row.balanceAfter = balanceAfter;
        row.createdAt = Instant.now();
        ledger.save(row);
    }
}

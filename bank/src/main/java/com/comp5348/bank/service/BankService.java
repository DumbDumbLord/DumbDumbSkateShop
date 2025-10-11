package com.comp5348.bank.service;

import com.comp5348.bank.domain.PaymentTxn;
import com.comp5348.bank.domain.TxStatus;
import com.comp5348.bank.domain.TxType;
import com.comp5348.bank.repo.PaymentTxnRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class BankService {
    private static final Logger log = LoggerFactory.getLogger(BankService.class);
    private final PaymentTxnRepository txns;

    public BankService(PaymentTxnRepository txns) { this.txns = txns; }

    @Transactional
    public PaymentTxn pay(Long orderId, BigDecimal amount, String idemKey, String mock)
            throws InterruptedException {

        // 幂等：相同 key 重放
        Optional<PaymentTxn> existed = txns.findByIdempotencyKey(idemKey);
        if (existed.isPresent()) return existed.get();

        if ("timeout".equalsIgnoreCase(mock)) {
            Thread.sleep(8000);  // 模拟超时
        }

        PaymentTxn t = new PaymentTxn();
        t.setType(TxType.PAYMENT);
        t.setOrderId(orderId);
        t.setAmount(amount);
        t.setIdempotencyKey(idemKey);

        if ("fail".equalsIgnoreCase(mock)) {
            t.setStatus(TxStatus.FAILED);
            t.setBankTxId(null);
        } else {
            t.setStatus(TxStatus.SUCCESS);
            t.setBankTxId("BK-" + orderId);
        }
        PaymentTxn saved = txns.save(t);
        log.info("PAYMENT orderId={} amount={} status={}", orderId, amount, saved.getStatus());
        return saved;
    }

    @Transactional
    public PaymentTxn refund(Long orderId, BigDecimal amount, String idemKey) {
        Optional<PaymentTxn> existed = txns.findByIdempotencyKey(idemKey);
        if (existed.isPresent()) return existed.get();

        PaymentTxn t = new PaymentTxn();
        t.setType(TxType.REFUND);
        t.setOrderId(orderId);
        t.setAmount(amount);
        t.setIdempotencyKey(idemKey);
        t.setStatus(TxStatus.REFUNDED);
        t.setBankTxId("RF-" + orderId);

        PaymentTxn saved = txns.save(t);
        log.info("REFUND orderId={} amount={} status={}", orderId, amount, saved.getStatus());
        return saved;
    }
}

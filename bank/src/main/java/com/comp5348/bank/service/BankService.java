package com.comp5348.bank.service;

import com.comp5348.bank.domain.BankAccount;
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
    private final AccountService accountService;
    
    // 商店收款账户的 userId
    private static final Long MERCHANT_USER_ID = 0L;

    public BankService(PaymentTxnRepository txns, AccountService accountService) { 
        this.txns = txns;
        this.accountService = accountService;
    }

    /**
     * 支付 - 从用户账户转账到商店账户
     * @param userId 用户ID
     * @param orderId 订单ID
     * @param amount 支付金额
     * @param idemKey 幂等键
     * @param mock 模拟参数（fail/timeout）
     */
    @Transactional
    public PaymentTxn pay(Long userId, Long orderId, BigDecimal amount, String idemKey, String mock)
            throws InterruptedException {

        // 幂等：相同 key 重放
        Optional<PaymentTxn> existed = txns.findByIdempotencyKey(idemKey);
        if (existed.isPresent()) {
            log.info("Payment already processed with idempotency key: {}", idemKey);
            return existed.get();
        }

        // 模拟超时
        if ("timeout".equalsIgnoreCase(mock)) {
            log.warn("Simulating payment timeout for order: {}", orderId);
            Thread.sleep(8000);  // 模拟超时
        }

        // 模拟失败
        if ("fail".equalsIgnoreCase(mock)) {
            log.warn("Simulating payment failure for order: {}", orderId);
        PaymentTxn t = new PaymentTxn();
        t.setType(TxType.PAYMENT);
        t.setOrderId(orderId);
        t.setAmount(amount);
        t.setIdempotencyKey(idemKey);
            t.setStatus(TxStatus.FAILED);
            t.setBankTxId(null);
            t.setDescription("Payment failed (simulated)");
            PaymentTxn saved = txns.save(t);
            log.info("PAYMENT orderId={} amount={} status=FAILED (simulated)", orderId, amount);
            return saved;
        }

        // 真实支付流程：从用户账户转账到商店账户
        try {
            // 获取用户账户
            BankAccount userAccount = accountService.findByUserId(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User account not found for userId: " + userId));
            
            // 获取商店收款账户
            BankAccount merchantAccount = accountService.findByUserId(MERCHANT_USER_ID)
                    .orElseThrow(() -> new IllegalArgumentException("Merchant account not found"));
            
            // 检查余额
            if (!userAccount.hasSufficientBalance(amount)) {
                log.warn("Insufficient balance for userId: {}, balance: {}, required: {}", 
                        userId, userAccount.getBalance(), amount);
                
                PaymentTxn t = new PaymentTxn();
                t.setType(TxType.PAYMENT);
                t.setOrderId(orderId);
                t.setAmount(amount);
                t.setIdempotencyKey(idemKey);
                t.setStatus(TxStatus.FAILED);
                t.setBankTxId(null);
                t.setFromAccountId(userAccount.getId());
                t.setToAccountId(merchantAccount.getId());
                t.setBalanceAfter(userAccount.getBalance());
                t.setDescription("Payment failed: Insufficient balance");
                PaymentTxn saved = txns.save(t);
                log.info("PAYMENT orderId={} amount={} status=FAILED (insufficient balance)", orderId, amount);
                return saved;
            }
            
            // 执行转账
            accountService.transfer(
                userAccount.getId(), 
                merchantAccount.getId(), 
                amount, 
                idemKey, 
                TxType.PAYMENT, 
                orderId,
                "Payment for order #" + orderId
            );
            
            // 返回交易记录
            PaymentTxn saved = txns.findByIdempotencyKey(idemKey)
                    .orElseThrow(() -> new IllegalStateException("Transaction not found after transfer"));
            
            log.info("✅ PAYMENT SUCCESS: orderId={} amount={} from account {} to merchant account {}", 
                    orderId, amount, userAccount.getAccountNumber(), merchantAccount.getAccountNumber());
            
            return saved;
            
        } catch (Exception e) {
            log.error("Payment error for order {}: {}", orderId, e.getMessage(), e);
            
            // 记录失败的交易
            PaymentTxn t = new PaymentTxn();
            t.setType(TxType.PAYMENT);
            t.setOrderId(orderId);
            t.setAmount(amount);
            t.setIdempotencyKey(idemKey);
            t.setStatus(TxStatus.FAILED);
            t.setBankTxId(null);
            t.setDescription("Payment error: " + e.getMessage());
        PaymentTxn saved = txns.save(t);
            log.info("PAYMENT orderId={} amount={} status=FAILED (error)", orderId, amount);
        return saved;
        }
    }

    /**
     * 退款 - 从商店账户转账回用户账户
     * @param userId 用户ID
     * @param orderId 订单ID
     * @param amount 退款金额
     * @param idemKey 幂等键
     */
    @Transactional
    public PaymentTxn refund(Long userId, Long orderId, BigDecimal amount, String idemKey) {
        Optional<PaymentTxn> existed = txns.findByIdempotencyKey(idemKey);
        if (existed.isPresent()) {
            log.info("Refund already processed with idempotency key: {}", idemKey);
            return existed.get();
        }

        try {
            // 获取用户账户
            BankAccount userAccount = accountService.findByUserId(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User account not found for userId: " + userId));
            
            // 获取商店收款账户
            BankAccount merchantAccount = accountService.findByUserId(MERCHANT_USER_ID)
                    .orElseThrow(() -> new IllegalArgumentException("Merchant account not found"));
            
            // 检查商店账户余额（理论上应该足够，因为之前收过款）
            if (!merchantAccount.hasSufficientBalance(amount)) {
                log.error("Merchant account has insufficient balance for refund. This should not happen!");
                throw new IllegalStateException("Merchant account insufficient balance");
            }
            
            // 执行转账：从商店账户转回用户账户
            accountService.transfer(
                merchantAccount.getId(), 
                userAccount.getId(), 
                amount, 
                idemKey, 
                TxType.REFUND, 
                orderId,
                "Refund for order #" + orderId
            );
            
            // 返回交易记录
            PaymentTxn saved = txns.findByIdempotencyKey(idemKey)
                    .orElseThrow(() -> new IllegalStateException("Transaction not found after refund"));
            
            log.info("✅ REFUND SUCCESS: orderId={} amount={} from merchant account {} to account {}", 
                    orderId, amount, merchantAccount.getAccountNumber(), userAccount.getAccountNumber());
            
            return saved;
            
        } catch (Exception e) {
            log.error("Refund error for order {}: {}", orderId, e.getMessage(), e);
            
            // 记录失败的退款
        PaymentTxn t = new PaymentTxn();
        t.setType(TxType.REFUND);
        t.setOrderId(orderId);
        t.setAmount(amount);
        t.setIdempotencyKey(idemKey);
            t.setStatus(TxStatus.FAILED);
            t.setBankTxId(null);
            t.setDescription("Refund error: " + e.getMessage());
        PaymentTxn saved = txns.save(t);
            log.info("REFUND orderId={} amount={} status=FAILED (error)", orderId, amount);
        return saved;
        }
    }
}

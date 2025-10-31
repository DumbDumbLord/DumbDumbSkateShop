package com.comp5348.bank.service;

import com.comp5348.bank.domain.AccountStatus;
import com.comp5348.bank.domain.AccountType;
import com.comp5348.bank.domain.BankAccount;
import com.comp5348.bank.domain.PaymentTxn;
import com.comp5348.bank.domain.TxStatus;
import com.comp5348.bank.domain.TxType;
import com.comp5348.bank.repo.BankAccountRepository;
import com.comp5348.bank.repo.PaymentTxnRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;

@Service
public class AccountService {
    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private static final SecureRandom random = new SecureRandom();
    
    private final BankAccountRepository accountRepo;
    private final PaymentTxnRepository txnRepo;
    
    public AccountService(BankAccountRepository accountRepo, PaymentTxnRepository txnRepo) {
        this.accountRepo = accountRepo;
        this.txnRepo = txnRepo;
    }
    
    /**
     * 创建银行账户
     */
    @Transactional
    public BankAccount createAccount(String holderName, AccountType accountType, Long userId, BigDecimal initialBalance) {
        String accountNumber = generateAccountNumber();
        
        BankAccount account = new BankAccount(accountNumber, holderName, accountType, userId, initialBalance);
        BankAccount saved = accountRepo.save(account);
        
        log.info("Created bank account: {} for user: {} with initial balance: {}", 
                accountNumber, holderName, initialBalance);
        
        // 如果有初始余额，记录一笔存款交易
        if (initialBalance != null && initialBalance.compareTo(BigDecimal.ZERO) > 0) {
            PaymentTxn txn = new PaymentTxn();
            txn.setType(TxType.DEPOSIT);
            txn.setStatus(TxStatus.SUCCESS);
            txn.setOrderId(0L); // 初始存款没有订单ID
            txn.setAmount(initialBalance);
            txn.setIdempotencyKey("INITIAL-DEPOSIT-" + accountNumber);
            txn.setBankTxId("DEP-" + accountNumber);
            txn.setToAccountId(saved.getId());
            txn.setBalanceAfter(initialBalance);
            txn.setDescription("Initial deposit for new account");
            txnRepo.save(txn);
        }
        
        return saved;
    }
    
    /**
     * 根据用户ID查询账户
     */
    public Optional<BankAccount> findByUserId(Long userId) {
        return accountRepo.findByUserId(userId);
    }
    
    /**
     * 根据账户号查询账户
     */
    public Optional<BankAccount> findByAccountNumber(String accountNumber) {
        return accountRepo.findByAccountNumber(accountNumber);
    }
    
    /**
     * 根据账户ID查询账户
     */
    public Optional<BankAccount> findById(Long accountId) {
        return accountRepo.findById(accountId);
    }
    
    /**
     * 查询账户余额
     */
    public BigDecimal getBalance(Long accountId) {
        return accountRepo.findById(accountId)
                .map(BankAccount::getBalance)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountId));
    }
    
    /**
     * 查询账户的交易历史
     */
    public List<PaymentTxn> getTransactionHistory(Long accountId) {
        return txnRepo.findAll().stream()
                .filter(txn -> accountId.equals(txn.getFromAccountId()) || accountId.equals(txn.getToAccountId()))
                .toList();
    }
    
    /**
     * 存款
     */
    @Transactional
    public BankAccount deposit(Long accountId, BigDecimal amount, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        
        BankAccount account = accountRepo.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountId));
        
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("Account is not active");
        }
        
        account.credit(amount);
        BankAccount saved = accountRepo.save(account);
        
        // 记录交易
        PaymentTxn txn = new PaymentTxn();
        txn.setType(TxType.DEPOSIT);
        txn.setStatus(TxStatus.SUCCESS);
        txn.setOrderId(0L);
        txn.setAmount(amount);
        txn.setIdempotencyKey("DEPOSIT-" + accountId + "-" + System.currentTimeMillis());
        txn.setBankTxId("DEP-" + System.currentTimeMillis());
        txn.setToAccountId(accountId);
        txn.setBalanceAfter(saved.getBalance());
        txn.setDescription(description != null ? description : "Deposit");
        txnRepo.save(txn);
        
        log.info("Deposited {} to account {}, new balance: {}", amount, accountId, saved.getBalance());
        
        return saved;
    }
    
    /**
     * 转账（内部使用，用于支付和退款）
     */
    @Transactional
    public void transfer(Long fromAccountId, Long toAccountId, BigDecimal amount, 
                        String idempotencyKey, TxType txType, Long orderId, String description) {
        
        // 幂等检查
        Optional<PaymentTxn> existed = txnRepo.findByIdempotencyKey(idempotencyKey);
        if (existed.isPresent()) {
            log.info("Transaction already exists with idempotency key: {}", idempotencyKey);
            return;
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }
        
        BankAccount fromAccount = accountRepo.findById(fromAccountId)
                .orElseThrow(() -> new IllegalArgumentException("From account not found: " + fromAccountId));
        BankAccount toAccount = accountRepo.findById(toAccountId)
                .orElseThrow(() -> new IllegalArgumentException("To account not found: " + toAccountId));
        
        if (fromAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("From account is not active");
        }
        if (toAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("To account is not active");
        }
        
        // 检查余额
        if (!fromAccount.hasSufficientBalance(amount)) {
            throw new IllegalArgumentException("Insufficient balance in account: " + fromAccountId);
        }
        
        // 扣款和入账
        fromAccount.debit(amount);
        toAccount.credit(amount);
        
        accountRepo.save(fromAccount);
        accountRepo.save(toAccount);
        
        // 记录交易
        PaymentTxn txn = new PaymentTxn();
        txn.setType(txType);
        txn.setStatus(TxStatus.SUCCESS);
        txn.setOrderId(orderId);
        txn.setAmount(amount);
        txn.setIdempotencyKey(idempotencyKey);
        txn.setBankTxId(generateTxId(txType));
        txn.setFromAccountId(fromAccountId);
        txn.setToAccountId(toAccountId);
        txn.setBalanceAfter(fromAccount.getBalance());
        txn.setDescription(description);
        txnRepo.save(txn);
        
        log.info("Transfer completed: {} from account {} to account {}, type: {}", 
                amount, fromAccountId, toAccountId, txType);
    }
    
    /**
     * 生成账户号
     */
    private String generateAccountNumber() {
        // 生成格式：BANK-XXXXXXXXXX (10位随机数字)
        long number = 1000000000L + (long)(random.nextDouble() * 9000000000L);
        return "BANK-" + number;
    }
    
    /**
     * 生成交易ID
     */
    private String generateTxId(TxType txType) {
        String prefix = switch(txType) {
            case PAYMENT -> "PAY";
            case REFUND -> "REF";
            case DEPOSIT -> "DEP";
        };
        return prefix + "-" + System.currentTimeMillis() + "-" + random.nextInt(1000);
    }
    
    /**
     * 获取所有账户
     */
    public List<BankAccount> getAllAccounts() {
        return accountRepo.findAll();
    }
}


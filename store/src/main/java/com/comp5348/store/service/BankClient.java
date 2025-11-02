// service/BankClient.java
package com.comp5348.store.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class BankClient {
    private static final Logger log = LoggerFactory.getLogger(BankClient.class);
    
    private final RestClient http;
    private final String base;

    public BankClient(RestClient http, @Value("${store.bank-base}") String base) {
        this.http = http; this.base = base;
    }

    /**
     * Payment - requires userId
     */
    public boolean pay(Long userId, Long orderId, BigDecimal amount, String idemKey, String mock) {
        Map<String,Object> body = Map.of(
            "userId", userId,
            "orderId", orderId, 
            "amount", amount, 
            "idempotencyKey", idemKey
        );
        String url = base + "/api/payments" + (mock != null ? "?mock=" + mock : "");
        
        try {
            var resp = http.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(body).retrieve()
                    .toEntity(Map.class);
            Object status = resp.getBody().get("status");
            return "SUCCESS".equals(status);
        } catch (Exception e) {
            log.error("Payment error: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Refund - requires userId
     */
    public void refund(Long userId, Long orderId, BigDecimal amount, String idemKey) {
        Map<String,Object> body = Map.of(
            "userId", userId,
            "orderId", orderId, 
            "amount", amount, 
            "idempotencyKey", idemKey
        );
        
        try {
            http.post().uri(base + "/api/refunds").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
        } catch (Exception e) {
            log.error("Refund error: {}", e.getMessage(), e);
            throw new RuntimeException("Refund failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Create bank account
     */
    public boolean createBankAccount(Long userId, String holderName, BigDecimal initialBalance) {
        Map<String,Object> body = Map.of(
            "holderName", holderName,
            "accountType", "PERSONAL",
            "userId", userId,
            "initialBalance", initialBalance
        );
        
        try {
            var resp = http.post()
                    .uri(base + "/api/accounts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toEntity(Map.class);
            
            log.info("Created bank account for user {}: {}", userId, resp.getBody());
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.error("Failed to create bank account for user {}: {}", userId, e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * Query user's bank account
     */
    public Map<String, Object> getBankAccount(Long userId) {
        try {
            var resp = http.get()
                    .uri(base + "/api/accounts/user/" + userId)
                    .retrieve()
                    .toEntity(Map.class);
            
            if (resp.getStatusCode().is2xxSuccessful()) {
                return resp.getBody();
            }
            return null;
        } catch (Exception e) {
            log.error("Failed to get bank account for user {}: {}", userId, e.getMessage());
            return null;
        }
    }
}

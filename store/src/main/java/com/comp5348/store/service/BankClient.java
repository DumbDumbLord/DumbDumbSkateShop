// service/BankClient.java
package com.comp5348.store.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class BankClient {
    private final RestClient http;
    private final String base;

    public BankClient(RestClient http, @Value("${store.bank-base}") String base) {
        this.http = http; this.base = base;
    }

    public boolean pay(Long orderId, BigDecimal amount, String idemKey, String mock) {
        Map<String,Object> body = Map.of("orderId", orderId, "amount", amount, "idempotencyKey", idemKey);
        String url = base + "/api/payments" + (mock != null ? "?mock=" + mock : "");
        var resp = http.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(body).retrieve()
                .toEntity(Map.class);
        Object status = resp.getBody().get("status");
        return "SUCCESS".equals(status);
    }

    public void refund(Long orderId, BigDecimal amount, String idemKey) {
        Map<String,Object> body = Map.of("orderId", orderId, "amount", amount, "idempotencyKey", idemKey);
        http.post().uri(base + "/api/refunds").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
    }
}

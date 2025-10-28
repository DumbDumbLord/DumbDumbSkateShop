package com.comp5348.store.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class EmailClient {
    private static final Logger log = LoggerFactory.getLogger(EmailClient.class);

    private final RestClient http;
    private final String base;

    public EmailClient(RestClient http, @Value("${store.email-base}") String base) {
        this.http = http;
        // 允许配置里末尾有/或没有/
        this.base = base != null && base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    /** 发送邮件；成功返回 true，失败仅记录日志不抛出（避免影响下单主流程）。 */
    public boolean send(Long orderId, String type, String to, String subject, String body) {
        Map<String, Object> payload = Map.of(
                "orderId", orderId,
                "type", type,
                "to", to,
                "subject", subject,
                "body", body
        );

        try {
            http.post()
                    .uri(base + "/api/email/send")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Email sent: orderId={}, type={}, to={}", orderId, type, to);
            return true;
        } catch (RestClientException ex) {
            log.warn("Email send failed: orderId={}, type={}, to={}, err={}",
                    orderId, type, to, ex.getMessage());
            return false;
        }
    }
}

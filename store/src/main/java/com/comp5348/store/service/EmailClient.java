// service/EmailClient.java
package com.comp5348.store.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class EmailClient {
    private final RestClient http;
    private final String base;

    public EmailClient(RestClient http, @Value("${store.email-base}") String base) {
        this.http = http; this.base = base;
    }

    public void send(Long orderId, String type, String to, String subject, String body) {
        Map<String,Object> payload = Map.of(
                "orderId", orderId, "type", type, "to", to, "subject", subject, "body", body
        );
        http.post().uri(base + "/api/email/send").contentType(MediaType.APPLICATION_JSON)
                .body(payload).retrieve().toBodilessEntity();
    }
}

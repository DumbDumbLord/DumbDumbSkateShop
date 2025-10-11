// service/DeliveryClient.java
package com.comp5348.store.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class DeliveryClient {
    private final RestClient http;
    private final String base;

    public DeliveryClient(RestClient http, @Value("${store.delivery-base}") String base) {
        this.http = http; this.base = base;
    }

    public Map createShipment(Long orderId, Long warehouseId, Long productId, int qty) {
        Map<String,Object> item = Map.of("warehouseId", warehouseId, "productId", productId, "qty", qty);
        Map<String,Object> body = Map.of("orderId", orderId, "items", List.of(item));
        return http.post().uri(base + "/api/shipments").contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().toEntity(Map.class).getBody();
    }
}

// service/DeliveryClient.java
package com.comp5348.store.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DeliveryClient {
    private final RestClient http;
    private final String base;

    public DeliveryClient(RestClient http, @Value("${store.delivery-base}") String base) {
        this.http = http; this.base = base;
    }

    /**
     * 创建单仓库配送（保留向后兼容）
     */
    public Map createShipment(Long orderId, Long warehouseId, Long productId, int qty) {
        Map<String,Object> item = Map.of("warehouseId", warehouseId, "productId", productId, "qty", qty);
        Map<String,Object> body = Map.of("orderId", orderId, "items", List.of(item));
        return http.post().uri(base + "/api/shipments").contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().toEntity(Map.class).getBody();
    }

    /**
     * 创建多仓库配送（一个订单，多个仓库取货点）
     * 
     * @param orderId 订单ID
     * @param allocations 仓库分配清单
     * @param productId 产品ID
     * @return 配送响应
     */
    public Map createMultiWarehouseShipment(Long orderId, 
                                           List<com.comp5348.store.dto.WarehouseAllocation> allocations,
                                           Long productId) {
        List<Map<String,Object>> items = allocations.stream()
            .map(alloc -> Map.of(
                "warehouseId", (Object) alloc.warehouseId(),
                "productId", (Object) productId,
                "qty", (Object) alloc.quantity()
            ))
            .collect(Collectors.toList());
        
        Map<String,Object> body = Map.of("orderId", orderId, "items", items);
        return http.post().uri(base + "/api/shipments")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(Map.class)
                .getBody();
    }
}
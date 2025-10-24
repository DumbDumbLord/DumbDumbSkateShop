// controller/OrderController.java
package com.comp5348.store.controller;

import com.comp5348.store.dto.CreateOrderRequest;
import com.comp5348.store.dto.OrderView;
import com.comp5348.store.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders = orders; }

    @PostMapping("/orders")
    public ResponseEntity<OrderView> createOrder(
            @RequestHeader("Idempotency-Key") String key,
            @RequestParam(value="bankMock", required=false) String bankMock,
            @Valid @RequestBody CreateOrderRequest req) {
        // 简化：演示用户固定 ID=1
        OrderView view = orders.placeSingleItem(1L, req.productId(), req.quantity(), key, bankMock);
        return ResponseEntity.ok(view);
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderView> getOrder(@PathVariable Long id) {
        OrderView v = orders.get(id);
        return v == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(v);
    }
}

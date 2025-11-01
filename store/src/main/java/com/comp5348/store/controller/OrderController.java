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
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:3001"})
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders = orders; }

    @PostMapping("/orders")
    public ResponseEntity<OrderView> create(
            @RequestHeader("Idempotency-Key") String key,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(value="bankMock", required=false) String bankMock,
            @Valid @RequestBody CreateOrderRequest req) throws InterruptedException {
        // 如果没有传userId，使用默认的演示用户ID=1
        Long actualUserId = userId != null ? userId : 1L;
        OrderView view = orders.placeSingleItem(actualUserId, req.productId(), req.quantity(), key, bankMock);
        return ResponseEntity.ok(view);
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderView> get(@PathVariable Long id) {
        OrderView v = orders.get(id);
        return v == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(v);
    }

    @GetMapping("/orders")
    public ResponseEntity<?> getAllOrders(@RequestParam(required = false) Long userId) {
        return ResponseEntity.ok(orders.getAllOrders(userId));
    }

    @PostMapping("/orders/{id}/cancel")
    public ResponseEntity<OrderView> cancelOrder(@PathVariable Long id) {
        OrderView v = orders.cancelOrder(id);
        return v == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(v);
    }
}

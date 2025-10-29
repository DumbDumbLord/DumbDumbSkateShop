// controller/OrderController.java
package com.comp5348.store.controller;

import com.comp5348.store.config.security.SecurityUtil;
import com.comp5348.store.dto.CancelOrderRequest;
import com.comp5348.store.dto.CreateOrderRequest;
import com.comp5348.store.dto.OrderListResponse;
import com.comp5348.store.dto.OrderView;
import com.comp5348.store.model.LoginUser;
import com.comp5348.store.model.User;
import com.comp5348.store.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders = orders; }

    @PostMapping
    public ResponseEntity<OrderView> createOrder(
            @RequestHeader("Idempotency-Key") String key,
            @RequestParam(value="bankMock", required=false) String bankMock,
            @Valid @RequestBody CreateOrderRequest req) {
        // 简化：演示用户固定 ID=1
        LoginUser currentUser = SecurityUtil.getCurrentUser();
        if (currentUser == null) {
            throw new RuntimeException("User not logged in");
        }
        User user = currentUser.getUser();
//        OrderView view = orders.placeSingleItem(1L, req.productId(), req.quantity(), key, bankMock);
        OrderView view = orders.placeSingleItem(user.getId(), req.productId(), req.quantity(), key, bankMock);
        return ResponseEntity.ok(view);
    }

//    @PostMapping("/pay")
//    public ResponseEntity<OrderView> payOrder(
//          @RequestHeader("Idempotency-Key") String key,
//          @RequestParam(value="bankMock", required=false) String bankMock,
//          @Valid @RequestBody PayOrderRequest req) {
//
//
//    }

    /**
     * cancel order
     */
    @PostMapping("/cancel")
    public ResponseEntity<OrderView> cancelOrder(
            @RequestHeader("Idempotency-Key") String key,
            @RequestParam(value="bankMock", required=false) String bankMock,
            @Valid @RequestBody CancelOrderRequest request) {
        OrderView view = orders.cancelOrder(request.getOrderId());
        return ResponseEntity.ok(view);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderView> getOrder(@PathVariable Long id) {
        OrderView v = orders.get(id);
        return v == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(v);
    }

    @GetMapping("/list")
    public ResponseEntity<List<OrderListResponse>> getAllOrders() {
        return ResponseEntity.ok(orders.getAllOrders());
    }
}

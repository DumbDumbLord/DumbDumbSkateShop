package com.comp5348.store.controller;

import com.comp5348.store.dto.CreateOrderRequest;
import com.comp5348.store.dto.OrderMessage;
import com.comp5348.store.service.RabbitMQProducer;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 异步订单控制器 - 使用消息队列处理订单
 */
@RestController
@RequestMapping("/api/async")
@CrossOrigin(origins = "http://localhost:3000")
public class AsyncOrderController {
    
    private final RabbitMQProducer mqProducer;

    public AsyncOrderController(RabbitMQProducer mqProducer) {
        this.mqProducer = mqProducer;
    }

    /**
     * 异步创建订单 - 立即返回，后台处理
     */
    @PostMapping("/orders")
    public ResponseEntity<?> createOrderAsync(
            @RequestHeader("Idempotency-Key") String key,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(value="bankMock", required=false) String bankMock,
            @Valid @RequestBody CreateOrderRequest req) {
        
        Long actualUserId = userId != null ? userId : 1L;
        
        // 创建订单消息
        OrderMessage message = new OrderMessage(
            actualUserId,
            req.productId(),
            req.quantity(),
            key,
            bankMock
        );
        
        // 发送到消息队列
        mqProducer.sendOrderMessage(message);
        
        // 立即返回（订单将在后台异步处理）
        return ResponseEntity.accepted().body(Map.of(
            "message", "Order received and is being processed",
            "idempotencyKey", key,
            "status", "PROCESSING"
        ));
    }
}


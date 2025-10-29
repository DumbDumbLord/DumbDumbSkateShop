package com.comp5348.store.model;

import com.comp5348.common.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Entity
@Table(name="orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false)
    private Long userId; // 简化：固定演示用户

    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private OrderStatus status; // CREATED, PAID, FULFILLED, FAILED, CANCELLING, CANCELLED

    @Column(nullable=false)
    private BigDecimal totalAmount;

    @Column(nullable=false, unique = true)
    private String idempotencyKey;

    private Instant createdAt = Instant.now();
}

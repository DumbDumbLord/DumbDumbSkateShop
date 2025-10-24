package com.comp5348.store.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Entity
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false)
    @JoinColumn(name="order_id")
    private Order order;

    @ManyToOne(optional=false)
    private Product product;

    @Column(nullable=false)
    private Integer qty;

    @Column(nullable=false)
    private BigDecimal priceAtOrder;
}

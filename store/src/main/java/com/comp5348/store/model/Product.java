package com.comp5348.store.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Entity
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false, unique=true)
    private String sku;

    @Column(nullable=false)
    private String name;

    @Column(nullable=false)
    private BigDecimal price;
}

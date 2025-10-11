package com.comp5348.store.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true) private String sku;
    @Column(nullable=false) private String name;
    @Column(nullable=false) private BigDecimal price;
    // getters/setters...
}

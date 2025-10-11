package com.comp5348.store.model;

import jakarta.persistence.*;

@Entity
public class Warehouse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false) private String name;
    private String location;
    // getters/setters...
}

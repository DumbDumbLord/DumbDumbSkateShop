package com.comp5348.delivery.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "shipment")
public class Shipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=32)
    private ShipmentStatus status = ShipmentStatus.REQUESTED;

    @Column(nullable=false)
    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public ShipmentStatus getStatus() { return status; }
    public void setStatus(ShipmentStatus status) { this.status = status; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

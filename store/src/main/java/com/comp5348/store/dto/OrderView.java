package com.comp5348.store.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * OrderView 是前端返回用的 DTO，不映射数据库。
 * 用于展示订单摘要信息和多仓库分配详情。
 */
public class OrderView {

    private Long orderId;                // 订单ID
    private String status;               // 订单状态（CREATED, PAID, FAILED, CANCELLED 等）
    private BigDecimal totalAmount;      // 订单总金额
    private List<WarehouseAllocation> allocations; // 多仓库分配详情

    // --- 构造方法 ---
    public OrderView(Long orderId, String status, BigDecimal totalAmount) {
        this.orderId = orderId;
        this.status = status;
        this.totalAmount = totalAmount;
    }

    public OrderView(Long orderId, String status, BigDecimal totalAmount, List<WarehouseAllocation> allocations) {
        this.orderId = orderId;
        this.status = status;
        this.totalAmount = totalAmount;
        this.allocations = allocations;
    }

    // --- Getter & Setter ---
    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public List<WarehouseAllocation> getAllocations() {
        return allocations;
    }

    public void setAllocations(List<WarehouseAllocation> allocations) {
        this.allocations = allocations;
    }
}

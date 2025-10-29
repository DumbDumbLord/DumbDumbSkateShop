package com.comp5348.store.dto;

/**
 * 仓库分配信息
 */
public record WarehouseAllocation(
    Long warehouseId,
    Long warehouseStockId,
    String warehouseName,
    Integer quantity
) {}



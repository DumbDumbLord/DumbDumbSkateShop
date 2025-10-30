package com.comp5348.store.dto;

/**
 * 仓库分配信息 - 表示从某个仓库分配的库存
 */
public record WarehouseAllocation(
    Long warehouseId,
    Long warehouseStockId,
    String warehouseName,
    Integer quantity
) {}


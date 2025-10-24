package com.comp5348.store.dto;

import lombok.Data;

@Data
public class InventoryRequest {
    private Long warehouseId;
    private Long productId;
    private Integer quantity;
}

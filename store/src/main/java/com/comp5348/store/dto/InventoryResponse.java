package com.comp5348.store.dto;

import lombok.Data;

@Data
public class InventoryResponse {
    private Long id;

    private Long warehouseId;

    private String warehouseName;

    private Long productId;

    private String productName;

    private Integer quantity;
}

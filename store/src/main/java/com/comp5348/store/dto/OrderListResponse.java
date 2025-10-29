package com.comp5348.store.dto;

import com.comp5348.common.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderListResponse {

    private Long orderId;

    private String productName;

    private Integer amount;

    private BigDecimal price;

    private BigDecimal totalPrice;

    private OrderStatus status;
}

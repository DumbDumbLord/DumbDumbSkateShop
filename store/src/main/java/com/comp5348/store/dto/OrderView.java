// dto/OrderView.java
package com.comp5348.store.dto;

import com.comp5348.common.enums.OrderStatus;
import com.comp5348.store.model.Order;

import java.math.BigDecimal;

public record OrderView(
        Long orderId,
        OrderStatus status,
        BigDecimal totalAmount
) {}

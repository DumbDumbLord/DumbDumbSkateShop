// dto/OrderView.java
package com.comp5348.store.dto;

import java.math.BigDecimal;

public record OrderView(
        Long orderId,
        String status,
        BigDecimal totalAmount
) {}

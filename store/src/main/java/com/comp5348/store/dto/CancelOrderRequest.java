package com.comp5348.store.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
public class CancelOrderRequest {
    Long orderId;
}

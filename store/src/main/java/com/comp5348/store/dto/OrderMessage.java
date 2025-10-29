package com.comp5348.store.dto;

import java.io.Serializable;

/**
 * 订单消息 - 用于RabbitMQ传输
 */
public record OrderMessage(
    Long userId,
    Long productId,
    Integer quantity,
    String idempotencyKey,
    String bankMock
) implements Serializable {}



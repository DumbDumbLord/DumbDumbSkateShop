package com.comp5348.store.dto;

import java.io.Serializable;

/**
 * 邮件消息 - 用于RabbitMQ传输
 */
public record EmailMessage(
    Long orderId,
    String eventType,
    String recipient,
    String subject,
    String body
) implements Serializable {}



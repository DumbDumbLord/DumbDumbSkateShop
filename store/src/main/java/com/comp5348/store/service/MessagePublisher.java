package com.comp5348.store.service;

import com.comp5348.store.config.RabbitMQConfig;
import com.comp5348.store.dto.DeliveryRequest;
import com.comp5348.store.dto.EmailNotification;
import com.comp5348.store.dto.RefundRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class MessagePublisher {
    private static final Logger log = LoggerFactory.getLogger(MessagePublisher.class);
    
    private final RabbitTemplate rabbitTemplate;

    public MessagePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRefundRequest(RefundRequest refundRequest) {
        try {
            rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_EXCHANGE,
                "refund.request",
                refundRequest
            );
            log.info("Published refund request for orderId: {}", refundRequest.orderId());
        } catch (Exception e) {
            log.error("Failed to publish refund request for orderId: {}, error: {}", 
                refundRequest.orderId(), e.getMessage(), e);
            throw new RuntimeException("Failed to publish refund request", e);
        }
    }

    public void publishEmailNotification(EmailNotification emailNotification) {
        try {
            rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_EXCHANGE,
                "email.notification",
                emailNotification
            );
            log.info("Published email notification for orderId: {}, type: {}", 
                emailNotification.orderId(), emailNotification.type());
        } catch (Exception e) {
            log.error("Failed to publish email notification for orderId: {}, error: {}", 
                emailNotification.orderId(), e.getMessage(), e);
            throw new RuntimeException("Failed to publish email notification", e);
        }
    }

    public void publishDeliveryRequest(DeliveryRequest deliveryRequest) {
        try {
            rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_EXCHANGE,
                "delivery.request",
                deliveryRequest
            );
            log.info("Published delivery request for orderId: {}", deliveryRequest.orderId());
        } catch (Exception e) {
            log.error("Failed to publish delivery request for orderId: {}, error: {}", 
                deliveryRequest.orderId(), e.getMessage(), e);
            throw new RuntimeException("Failed to publish delivery request", e);
        }
    }
}

package com.comp5348.store.service;

import com.comp5348.store.config.RabbitMQConfig;
import com.comp5348.store.dto.DeliveryRequest;
import com.comp5348.store.dto.EmailNotification;
import com.comp5348.store.dto.RefundRequest;
import com.comp5348.store.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class MessagePublisher {
    private static final Logger log = LoggerFactory.getLogger(MessagePublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final WebSocketNotificationService webSocketNotificationService;
    private final OrderRepository orderRepository;

    public MessagePublisher(RabbitTemplate rabbitTemplate, 
                           WebSocketNotificationService webSocketNotificationService,
                           OrderRepository orderRepository) {
        this.rabbitTemplate = rabbitTemplate;
        this.webSocketNotificationService = webSocketNotificationService;
        this.orderRepository = orderRepository;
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
            
            // Send WebSocket notification for specific statuses
            String status = emailNotification.type();
            if (isStatusForNotification(status)) {
                try {
                    // Get user ID from order
                    var orderOpt = orderRepository.findById(emailNotification.orderId());
                    if (orderOpt.isPresent()) {
                        Long userId = orderOpt.get().getUserId();
                        webSocketNotificationService.sendNotificationToUser(
                            userId,
                            status,
                            emailNotification.subject(),
                            emailNotification.body(),
                            emailNotification.orderId()
                        );
                    }
                } catch (Exception wsError) {
                    log.warn("Failed to send WebSocket notification for orderId: {}, error: {}",
                        emailNotification.orderId(), wsError.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Failed to publish email notification for orderId: {}, error: {}",
                emailNotification.orderId(), e.getMessage(), e);
            throw new RuntimeException("Failed to publish email notification", e);
        }
    }
    
    private boolean isStatusForNotification(String status) {
        if (status == null) return false;
        String upperStatus = status.toUpperCase();
        return upperStatus.equals("PAID") ||
               upperStatus.equals("PICKUP") ||
               upperStatus.equals("IN_TRANSIT") ||
               upperStatus.equals("CANCELLED") ||
               upperStatus.equals("REFUNDED") ||
               upperStatus.equals("PACKAGE_MISSING") ||
               upperStatus.equals("OUT_FOR_DELIVERY") ||
               upperStatus.equals("DELIVERED") ||
               upperStatus.equals("LOST");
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

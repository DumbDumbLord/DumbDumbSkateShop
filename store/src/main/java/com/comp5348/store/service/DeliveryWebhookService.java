package com.comp5348.store.service;

import com.comp5348.common.util.EmailMessageTemplate;
import com.comp5348.store.dto.DeliveryWebhookPayload;
import com.comp5348.store.dto.EmailNotification;
import com.comp5348.store.dto.RefundRequest;
import com.comp5348.store.model.DeliveryEvent;
import com.comp5348.store.model.Order;
import com.comp5348.store.model.User;
import com.comp5348.store.repository.DeliveryEventRepository;
import com.comp5348.store.repository.OrderRepository;
import com.comp5348.store.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class DeliveryWebhookService {
    private static final Logger log = LoggerFactory.getLogger(DeliveryWebhookService.class);

    private final DeliveryEventRepository events;
    private final OrderRepository orders;
    private final MessagePublisher messagePublisher;
    private final UserRepository userRepository;

    public DeliveryWebhookService(DeliveryEventRepository events, OrderRepository orders,
                                  MessagePublisher messagePublisher, UserRepository userRepository) {
        this.events = events;
        this.orders = orders;
        this.messagePublisher = messagePublisher;
        this.userRepository = userRepository;
    }

    @Transactional
    public void handle(DeliveryWebhookPayload p) {
        String status = (p.newStatus() == null ? "" : p.newStatus()).toUpperCase(Locale.ROOT);

        // 幂等：同一个 (shipmentId, status) 已处理则直接返回
        if (events.findByShipmentIdAndEventType(p.shipmentId(), status).isPresent()) {
            log.info("Duplicate delivery event ignored: shipment={} status={}", p.shipmentId(), status);
            return;
        }

        // 入库事件
        DeliveryEvent ev = new DeliveryEvent(p.shipmentId(), p.orderId(), status, p.eventTime());
        events.save(ev);

        // 获取订单信息
        Order o = orders.findById(p.orderId()).orElse(null);
        if (o == null) {
            log.warn("Order not found for delivery callback: orderId={}", p.orderId());
            return;
        }

        // 获取用户邮箱
        String userEmail = getUserEmail(o.getUserId());

        // 根据配送状态发送邮件通知
        switch (status) {
            case "PICKUP" -> {
                // 要求: "when DeliveryCo has picked up the goods (and they're now in their depot)"
                var emailContent = EmailMessageTemplate.getShipmentStatusMessage("PICKUP");
                sendEmailNotification(o.getId(), "PICKUP", userEmail,
                        emailContent.subject(),
                        emailContent.body());
                log.info("Order {} - PICKUP notification sent", o.getId());
            }
            case "IN_TRANSIT" -> {
                // 要求: "when they're on the delivery truck"
                var emailContent = EmailMessageTemplate.getShipmentStatusMessage("IN_TRANSIT");
                sendEmailNotification(o.getId(), "IN_TRANSIT", userEmail,
                        emailContent.subject(),
                        emailContent.body());
                log.info("Order {} - IN_TRANSIT notification sent", o.getId());
            }
            case "OUT_FOR_DELIVERY" -> {
                // 要求: "when they're on the delivery truck"
                var emailContent = EmailMessageTemplate.getShipmentStatusMessage("OUT_FOR_DELIVERY");
                sendEmailNotification(o.getId(), "OUT_FOR_DELIVERY", userEmail,
                        emailContent.subject(),
                        emailContent.body());
                log.info("Order {} - OUT_FOR_DELIVERY notification sent", o.getId());
            }
            case "DELIVERED" -> {
                // 要求: "when DeliveryCo claims that the delivery is complete"
                if (!"FULFILLED".equalsIgnoreCase(o.getStatus())) {
                    o.setStatus("FULFILLED");
                    orders.save(o);
                    log.info("Order {} -> FULFILLED", o.getId());
                }
                var emailContent = EmailMessageTemplate.getShipmentStatusMessage("DELIVERED");
                sendEmailNotification(o.getId(), "DELIVERED", userEmail,
                        emailContent.subject(),
                        emailContent.body());
                log.info("Order {} -> FULFILLED, notification sent", o.getId());
            }
            case "LOST" -> {
                if (!"CANCELLED".equalsIgnoreCase(o.getStatus())) {
                    o.setStatus("CANCELLED");
                    orders.save(o);
                    log.info("Order {} -> CANCELLED (due to loss)", o.getId());
                }
                
                // Send LOST email notification
                var emailContent = EmailMessageTemplate.getShipmentStatusMessage("LOST");
                sendEmailNotification(o.getId(), "LOST", userEmail,
                        emailContent.subject(),
                        emailContent.body());
                
                // Trigger refund for lost package
                if (o.getTotalAmount() != null && o.getTotalAmount().compareTo(java.math.BigDecimal.ZERO) > 0) {
                    String refundIdemKey = o.getIdempotencyKey() != null ? 
                            o.getIdempotencyKey() + "-lost-refund" : 
                            "lost-refund-" + o.getId() + "-" + System.currentTimeMillis();
                    RefundRequest refundRequest = new RefundRequest(
                            o.getId(),
                            o.getTotalAmount(),
                            refundIdemKey,
                            o.getUserId()
                    );
                    messagePublisher.publishRefundRequest(refundRequest);
                    log.info("Published refund request for lost order {}: amount={}", o.getId(), o.getTotalAmount());
                }
                
                log.info("Order {} -> LOST, notification and refund request sent", o.getId());
            }
            case "REQUESTED" -> {
                // 配送请求已接收（可选通知）
                log.info("Order {} - REQUESTED status received", o.getId());
            }
            default -> {
                log.info("Order {} - Status {} received (no notification configured)", o.getId(), status);
            }
        }
    }

    /**
     * 发送邮件通知（通过 RabbitMQ）
     */
    private void sendEmailNotification(Long orderId, String type, String toEmail, String subject, String body) {
        EmailNotification emailNotification = new EmailNotification(
                orderId, type, toEmail, subject, body
        );
        messagePublisher.publishEmailNotification(emailNotification);
        log.info("Published email notification for orderId: {}, type: {}", orderId, type);
    }

    /**
     * 获取用户邮箱
     */
    private String getUserEmail(Long userId) {
        return userRepository.findById(userId)
                .map(User::getEmail)
                .orElse("customer@example.com");
    }

}

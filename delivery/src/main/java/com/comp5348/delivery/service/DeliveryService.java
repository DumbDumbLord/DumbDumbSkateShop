package com.comp5348.delivery.service;

import com.comp5348.delivery.domain.*;
import com.comp5348.delivery.repo.*;
import jakarta.transaction.Transactional;
import org.slf4j.Logger; 
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;
import com.comp5348.delivery.client.StoreGrpcClient;
import com.comp5348.delivery.client.StoreRestClient;
import com.comp5348.delivery.dto.RefundRequest;
import com.comp5348.delivery.dto.EmailNotification;
import com.comp5348.delivery.config.RabbitMQConfig;
import com.comp5348.common.util.EmailMessageTemplate;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class DeliveryService {
    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

    private final ShipmentRepository shipments;
    private final ShipmentItemRepository items;
    private final ShipmentEventRepository events;
    private final RestClient http;
    private final String callbackUrl;
    private final double lossRate;
    private final Random random = new Random();
    private final StoreGrpcClient storeGrpcClient;
    private final StoreRestClient storeRestClient;
    private final RabbitTemplate rabbitTemplate;
    private final boolean useRest;

    public DeliveryService(ShipmentRepository shipments,
                          ShipmentItemRepository items,
                          ShipmentEventRepository events,
                          RestClient http,
                          @Value("${delivery.callback-url}") String callbackUrl,
                          @Value("${delivery.loss-rate:0.05}") double lossRate,
                          @Value("${delivery.use-rest-client:true}") boolean useRest,
                          @Autowired(required = false) StoreGrpcClient storeGrpcClient,
                          StoreRestClient storeRestClient,
                          RabbitTemplate rabbitTemplate) {
        this.shipments = shipments; this.items = items; this.events = events;
        this.http = http; this.callbackUrl = callbackUrl; this.lossRate = lossRate;
        this.storeGrpcClient = storeGrpcClient;
        this.storeRestClient = storeRestClient;
        this.rabbitTemplate = rabbitTemplate;
        this.useRest = useRest;
        
        if (useRest) {
            log.info("✅ DeliveryService configured to use REST API client");
        } else {
            log.info("✅ DeliveryService configured to use gRPC client");
        }
    }

    @Transactional
    public Shipment createShipment(Long orderId, List<Map<String,Object>> reqItems) {
        // Only allow shipment creation if order is PAID
        boolean isPaid = useRest ? 
            storeRestClient.isPaid(orderId) : 
            (storeGrpcClient != null && storeGrpcClient.isPaid(orderId));
            
        if (!isPaid) {
            log.warn("Rejecting shipment creation. Order {} is not PAID. Discarding delivery request.", orderId);
            // Return null to indicate rejection without triggering retry
            // This allows RabbitMQ to acknowledge and remove the message
            return null;
        }
        Shipment s = new Shipment();
        s.setOrderId(orderId);
        s.setStatus(ShipmentStatus.REQUESTED);
        shipments.save(s);

        // check

        for (Map<String,Object> it : reqItems) {
            ShipmentItem si = new ShipmentItem();
            si.setShipment(s);
            si.setWarehouseId(Long.valueOf(it.get("warehouseId").toString()));
            si.setProductId(Long.valueOf(it.get("productId").toString()));
            si.setQty(Integer.valueOf(it.get("qty").toString()));
            items.save(si);
        }
        recordEvent(s, "REQUESTED");
        log.info("Created shipment {} for order {}", s.getId(), orderId);
        return s;
    }

    /** 每 step-seconds 推进一次；在 application.yml 里配置 */
    @Scheduled(fixedDelayString = "${delivery.step-seconds:5}000")
    public void advanceAll() {
        var inProgress = shipments.findByStatusIn(
                List.of(ShipmentStatus.REQUESTED, ShipmentStatus.PICKUP,
                        ShipmentStatus.IN_TRANSIT, ShipmentStatus.OUT_FOR_DELIVERY));

        for (Shipment s : inProgress) {
            // Ensure the related order is still PAID before advancing
            if (!storeGrpcClient.isPaid(s.getOrderId())) {
                log.warn("Skipping advance for shipment {} because order {} is not PAID", s.getId(), s.getOrderId());
                continue;
            }
            // 模拟丢包：本轮跳过一次回调/推进
            if (random.nextDouble() < lossRate) {
                log.error("Simulated loss for shipment {} (no callback this tick)", s.getId());
                
                // Handle delivery loss: refund and notify customer
                try {
                    log.info("Processing delivery loss for shipment {}, order {}", s.getId(), s.getOrderId());
                    
                    // Get order and user info
                    var orderInfoOpt = storeGrpcClient.getOrderInfo(s.getOrderId());
                    if (orderInfoOpt.isEmpty()) {
                        log.error("Could not find order info for orderId: {}", s.getOrderId());
                        continue;
                    }
                    
                    var orderInfo = orderInfoOpt.get();
                    String userEmail = orderInfo.email();
                    
                    // Log user email
                    log.info("User email for refund notification: {}", userEmail);
                    
                    // Publish refund request
                    String refundIdemKey = "delivery-loss-refund-" + s.getOrderId();
                    RefundRequest refundRequest = new RefundRequest(
                        s.getOrderId(),
                        orderInfo.totalAmount(),
                        refundIdemKey,
                        orderInfo.userId()
                    );
                    
                    rabbitTemplate.convertAndSend(
                        RabbitMQConfig.ORDER_EXCHANGE,
                        "refund.request",
                        refundRequest
                    );
                    log.info("Published refund request for orderId: {}, amount: {}", s.getOrderId(), orderInfo.totalAmount());
                    
                    // Publish email notification
                    var emailContent = EmailMessageTemplate.getOrderStatusMessage("PACKAGE_MISSING");
                    EmailNotification emailNotification = new EmailNotification(
                        s.getOrderId(),
                        "PACKAGE_MISSING",
                        userEmail,
                        emailContent.subject(),
                        emailContent.body()
                    );
                    
                    rabbitTemplate.convertAndSend(
                        RabbitMQConfig.ORDER_EXCHANGE,
                        "email.notification",
                        emailNotification
                    );
                    log.info("Published email notification for package missing, orderId: {}", s.getOrderId());
                    
                } catch (Exception e) {
                    log.error("Failed to process delivery loss for shipment {}: {}", s.getId(), e.getMessage(), e);
                }
                
                // Update shipment status to LOST
                s.setStatus(ShipmentStatus.LOST);
                s.setUpdatedAt(Instant.now());
                shipments.save(s);
                recordEvent(s, ShipmentStatus.LOST.name());
                
                // Update order status to CANCELLED in database
                storeGrpcClient.updateOrderStatus(s.getOrderId(), "CANCELLED");
                log.info("Updated order {} status to CANCELLED due to shipment loss", s.getOrderId());
                
                break;
            }

            ShipmentStatus next = s.getStatus().next();
            if (next == s.getStatus()) continue;

            s.setStatus(next);
            s.setUpdatedAt(Instant.now());
            shipments.save(s);
            recordEvent(s, next.name());

            // Send email notification for shipment status changes
            try {
                var orderInfoOpt = storeGrpcClient.getOrderInfo(s.getOrderId());
                if (orderInfoOpt.isPresent()) {
                    String userEmail = orderInfoOpt.get().email();
                    var emailContent = EmailMessageTemplate.getShipmentStatusMessage(next.name());
                    EmailNotification emailNotification = new EmailNotification(
                        s.getOrderId(),
                        next.name(),
                        userEmail,
                        emailContent.subject(),
                        emailContent.body()
                    );
                    
                    rabbitTemplate.convertAndSend(
                        RabbitMQConfig.ORDER_EXCHANGE,
                        "email.notification",
                        emailNotification
                    );
                    log.info("Published email notification for shipment status {} to orderId: {}", next, s.getOrderId());
                }
            } catch (Exception e) {
                log.error("Failed to publish email notification for shipment {}: {}", s.getId(), e.getMessage());
            }

            // 回调 Store
            try {
                http.post().uri(callbackUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "shipmentId", s.getId(),
                                "orderId", s.getOrderId(),
                                "newStatus", next.name(),
                                "eventTime", Instant.now().toString()))
                        .retrieve().toBodilessEntity();
                log.info("Callback sent to Store for shipment {} status {}", s.getId(), next);
            } catch (Exception e) {
                log.error("Callback failed for shipment {}: {}", s.getId(), e.getMessage());
            }
        }
    }

    private void recordEvent(Shipment s, String type) {
        ShipmentEvent ev = new ShipmentEvent();
        ev.setShipment(s); ev.setEventType(type);
        events.save(ev);
    }
}

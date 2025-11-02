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
import com.comp5348.delivery.client.EmailGrpcClient;
import com.comp5348.delivery.client.StoreRestClient;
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
    private final EmailGrpcClient emailGrpcClient;
    private final StoreRestClient storeRestClient;

    public DeliveryService(ShipmentRepository shipments,
                          ShipmentItemRepository items,
                          ShipmentEventRepository events,
                          RestClient http,
                          @Value("${delivery.callback-url}") String callbackUrl,
                          @Value("${delivery.loss-rate:0.05}") double lossRate,
                          @Autowired(required = false) EmailGrpcClient emailGrpcClient,
                          StoreRestClient storeRestClient) {
        this.shipments = shipments; this.items = items; this.events = events;
        this.http = http; this.callbackUrl = callbackUrl; this.lossRate = lossRate;
        this.emailGrpcClient = emailGrpcClient;
        this.storeRestClient = storeRestClient;

        log.info("DeliveryService configured with EmailGrpcClient and StoreRestClient");
    }

    @Transactional
    public Shipment createShipment(Long orderId, List<Map<String,Object>> reqItems) {
        // Only allow shipment creation if order is PAID
        boolean isPaid = storeRestClient.isPaid(orderId);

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

    /** Advance all in-progress shipments to the next status periodically */
    @Scheduled(fixedDelayString = "${delivery.step-seconds:5}000")
    public void advanceAll() {
        var inProgress = shipments.findByStatusIn(
                List.of(ShipmentStatus.REQUESTED, ShipmentStatus.PICKUP,
                        ShipmentStatus.IN_TRANSIT, ShipmentStatus.OUT_FOR_DELIVERY));

        for (Shipment s : inProgress) {
            // Check if order is cancelled before doing anything
            boolean isOrderCancelled = storeRestClient.isOrderCancelled(s.getOrderId());
            if (isOrderCancelled) {
                log.info("Order {} is cancelled, skipping shipment {} processing", s.getOrderId(), s.getId());
                continue;
            }

            // Simulate delivery loss
            if (random.nextDouble() < lossRate) {
                log.error("Simulated loss for shipment {} (no callback this tick)", s.getId());

                // Handle delivery loss: refund and notify customer via Email gRPC service
                try {
                    log.info("Processing delivery loss for shipment {}, order {}", s.getId(), s.getOrderId());

                    // Get order and user info from Store REST API
                    var orderInfoOpt = storeRestClient.getOrderInfo(s.getOrderId());
                    if (orderInfoOpt.isEmpty()) {
                        log.error("Could not find order info for orderId: {}", s.getOrderId());
                        continue;
                    }

                    var orderInfo = orderInfoOpt.get();

                    // Send delivery loss notification via Email gRPC service
                    // Email service will handle: sending email + callback to Store + refund request
                    boolean success = emailGrpcClient.sendDeliveryLossNotification(
                        s.getOrderId(),
                        s.getId(),
                        orderInfo.userId(),
                        orderInfo.email(),
                        orderInfo.totalAmount().toString()
                    );

                    if (success) {
                        log.info("Delivery loss notification sent successfully for orderId: {}", s.getOrderId());
                    } else {
                        log.warn("Failed to send delivery loss notification for orderId: {}", s.getOrderId());
                    }

                } catch (Exception e) {
                    log.error("Failed to process delivery loss for shipment {}: {}", s.getId(), e.getMessage(), e);
                }

                // Update shipment status to LOST
                s.setStatus(ShipmentStatus.LOST);
                s.setUpdatedAt(Instant.now());
                shipments.save(s);
                recordEvent(s, ShipmentStatus.LOST.name());

                break;
            }

            ShipmentStatus next = s.getStatus().next();
            if (next == s.getStatus()) continue;

            // Re-check order status (order might have been cancelled between the check at loop start and here)
            isOrderCancelled = storeRestClient.isOrderCancelled(s.getOrderId());
            if (isOrderCancelled) {
                log.info("Order {} is cancelled, stopping shipment {} progression at status {}", 
                        s.getOrderId(), s.getId(), s.getStatus());
                // Stop progression for cancelled orders - don't send notifications
                continue;
            }

            s.setStatus(next);
            s.setUpdatedAt(Instant.now());
            shipments.save(s);
            recordEvent(s, next.name());

            // Send email notification for shipment status changes via Email gRPC service
            try {
                // Get user email from Store REST API
                var orderInfoOpt = storeRestClient.getOrderInfo(s.getOrderId());
                if (orderInfoOpt.isPresent()) {
                    // Final check: order might have been cancelled just before sending notification
                    boolean stillCancelled = storeRestClient.isOrderCancelled(s.getOrderId());
                    if (stillCancelled) {
                        log.info("Order {} is cancelled, skipping notification for shipment {} status {}", 
                                s.getOrderId(), s.getId(), next);
                        continue;
                    }

                    String userEmail = orderInfoOpt.get().email();

                    // Send shipment notification via Email gRPC service
                    // Email service will handle: sending email + callback to Store
                    boolean success = emailGrpcClient.sendShipmentNotification(
                        s.getOrderId(),
                        s.getId(),
                        next.name(),
                        userEmail
                    );

                    if (success) {
                        log.info("Shipment notification sent successfully for shipment {} status {}", s.getId(), next);
                    } else {
                        log.warn("Failed to send shipment notification for shipment {}", s.getId());
                    }
                } else {
                    log.warn("Could not find order info for notification, orderId: {}", s.getOrderId());
                }
            } catch (Exception e) {
                log.error("Failed to send email notification for shipment {}: {}", s.getId(), e.getMessage());
            }
        }
    }

    private void recordEvent(Shipment s, String type) {
        ShipmentEvent ev = new ShipmentEvent();
        ev.setShipment(s); ev.setEventType(type);
        events.save(ev);
    }
}

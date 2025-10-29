package com.comp5348.store.service;

import com.comp5348.store.dto.DeliveryWebhookPayload;
import com.comp5348.store.model.DeliveryEvent;
import com.comp5348.store.model.Order;
import com.comp5348.store.repository.DeliveryEventRepository;
import com.comp5348.store.repository.OrderRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class DeliveryWebhookService {
    private static final Logger log = LoggerFactory.getLogger(DeliveryWebhookService.class);

    private final DeliveryEventRepository events;
    private final OrderRepository orders;
    private final EmailClient emailClient;

    public DeliveryWebhookService(DeliveryEventRepository events, OrderRepository orders, EmailClient emailClient) {
        this.events = events; this.orders = orders; this.emailClient = emailClient;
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

        // 推进订单状态（只允许“前进不后退”）
        Order o = orders.findById(p.orderId()).orElse(null);
        if (o == null) {
            log.warn("Order not found for delivery callback: orderId={}", p.orderId());
            return;
        }

        switch (status) {
            case "PICKUP", "PICKED_UP" -> {
                // 货物已从仓库取走，现在在配送中心
                emailClient.send(o.getId(), "PICKED_UP", "customer@example.com",
                        "Order Picked Up",
                        "Good news! Your order #" + o.getId() + " has been picked up from the warehouse and is now at the delivery center.");
                log.info("Order {} - Goods picked up from warehouse", o.getId());
            }
            case "IN_TRANSIT", "ON_THE_WAY" -> {
                // 货物在配送车上
                emailClient.send(o.getId(), "IN_TRANSIT", "customer@example.com",
                        "Order On The Way",
                        "Your order #" + o.getId() + " is on the delivery truck and heading your way!");
                log.info("Order {} - In transit", o.getId());
            }
            case "OUT_FOR_DELIVERY" -> {
                // 即将送达
                emailClient.send(o.getId(), "OUT_FOR_DELIVERY", "customer@example.com",
                        "Order Out for Delivery",
                        "Your order #" + o.getId() + " is out for delivery and will arrive soon!");
                log.info("Order {} - Out for delivery", o.getId());
            }
            case "DELIVERED" -> {
                if (!"FULFILLED".equalsIgnoreCase(o.getStatus())) {
                    o.setStatus("FULFILLED");
                    orders.save(o);
                    emailClient.send(o.getId(), "DELIVERED", "customer@example.com",
                            "Order Delivered",
                            "Great! Your order #" + o.getId() + " has been successfully delivered. Thank you for your purchase!");
                    log.info("Order {} -> FULFILLED (delivered)", o.getId());
                }
            }
            case "LOST" -> {
                if (!"LOST".equalsIgnoreCase(o.getStatus())) {
                    o.setStatus("LOST");
                    orders.save(o);
                    emailClient.send(o.getId(), "LOST", "customer@example.com",
                            "Delivery Issue - Order Lost",
                            "We're sorry, but order #" + o.getId() + " appears to be lost in transit. Please contact customer service for a refund or replacement.");
                    log.info("Order {} -> LOST", o.getId());
                }
            }
            default -> {
                // 其他状态仅记录事件
                log.info("Order {} - Delivery event: {}", o.getId(), status);
            }
        }
    }
}

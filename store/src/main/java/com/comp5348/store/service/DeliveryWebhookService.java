package com.comp5348.store.service;

import com.comp5348.store.dto.DeliveryWebhookPayload;
import com.comp5348.store.model.DeliveryEvent;
import com.comp5348.store.model.Order;
import com.comp5348.store.repository.DeliveryEventRepository;
import com.comp5348.store.repository.OrderRepository;
import com.comp5348.common.util.EmailMessageTemplate;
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
            case "DELIVERED" -> {
                if (!"FULFILLED".equalsIgnoreCase(o.getStatus())) {
                    o.setStatus("FULFILLED");
                    orders.save(o);
                    //var emailContent = EmailMessageTemplate.getOrderStatusMessage("DELIVERED");
                    //emailClient.send(o.getId(), "DELIVERED", "customer@example.com",
                    //        emailContent.subject(), emailContent.body());
                    log.info("Order {} -> FULFILLED", o.getId());
                }
            }
            case "LOST" -> {
                if (!"CANCELLED".equalsIgnoreCase(o.getStatus())) {
                    o.setStatus("CANCELLED");
                    orders.save(o);
                    var emailContent = EmailMessageTemplate.getOrderStatusMessage("LOST");
                    emailClient.send(o.getId(), "LOST", "customer@example.com",
                            emailContent.subject(), emailContent.body());
                    log.info("Order {} -> CANCELLED (due to loss)", o.getId());
                }
            }
            // 其它阶段（PICKUP/IN_TRANSIT/OUT_FOR_DELIVERY 等）你可选择：
            // 1) 不改订单主状态，仅记录事件（当前做法）
            // 2) 如果想展示进度，可在 Order 中新增 progress 字段或建 order_event 表
            default -> {
                // 仅记录事件，保持现状
            }
        }
    }
}

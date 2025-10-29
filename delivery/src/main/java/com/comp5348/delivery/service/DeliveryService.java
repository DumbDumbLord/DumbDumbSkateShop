package com.comp5348.delivery.service;

import com.comp5348.delivery.domain.*;
import com.comp5348.delivery.repo.*;
import jakarta.transaction.Transactional;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;
import com.comp5348.delivery.repo.OrderStatusRepository;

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
    private final OrderStatusRepository orderStatusRepo;

    public DeliveryService(ShipmentRepository shipments,
                           ShipmentItemRepository items,
                           ShipmentEventRepository events,
                           RestClient http,
                           @Value("${delivery.callback-url}") String callbackUrl,
                           @Value("${delivery.loss-rate:0.05}") double lossRate,
                           OrderStatusRepository orderStatusRepo) {
        this.shipments = shipments; this.items = items; this.events = events;
        this.http = http; this.callbackUrl = callbackUrl; this.lossRate = lossRate;
        this.orderStatusRepo = orderStatusRepo;
    }

    @Transactional
    public Shipment createShipment(Long orderId, List<Map<String,Object>> reqItems) {
        // Only allow shipment creation if order is PAID
        if (!orderStatusRepo.isPaid(orderId)) {
            log.warn("Rejecting shipment creation. Order {} is not PAID", orderId);
            throw new IllegalStateException("Order is not PAID");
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
            if (!orderStatusRepo.isPaid(s.getOrderId())) {
                log.warn("Skipping advance for shipment {} because order {} is not PAID", s.getId(), s.getOrderId());
                continue;
            }
            // 模拟丢包：本轮跳过一次回调/推进
            if (random.nextDouble() < lossRate) {
                log.warn("Simulated loss for shipment {} (no callback this tick)", s.getId());
                continue;
            }

            ShipmentStatus next = s.getStatus().next();
            if (next == s.getStatus()) continue;

            s.setStatus(next);
            s.setUpdatedAt(Instant.now());
            shipments.save(s);
            recordEvent(s, next.name());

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

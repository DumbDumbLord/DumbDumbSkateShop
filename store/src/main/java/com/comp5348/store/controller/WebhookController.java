// controller/WebhookController.java
package com.comp5348.store.controller;

import com.comp5348.store.dto.DeliveryWebhookPayload;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {
    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    @PostMapping("/delivery")
    public ResponseEntity<Void> onDelivery(@RequestBody DeliveryWebhookPayload payload) {
        // 最小实现：这里只打印，你可以在此把订单状态从 PAID → FULFILLED
        log.info("Delivery event: orderId={} shipmentId={} status={}",
                payload.orderId(), payload.shipmentId(), payload.newStatus());
        return ResponseEntity.ok().build();
    }
}

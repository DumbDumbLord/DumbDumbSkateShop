package com.comp5348.bank.api;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 最小支付/退款模拟：
 * - 幂等：按照 idempotencyKey 记忆并复用结果
 * - 失败/超时：通过 ?mock=fail 或 ?mock=timeout 触发
 */
@RestController
@RequestMapping("/api")
public class PaymentController {
    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    // 简易幂等存根：idempotencyKey -> 响应
    private final Map<String, PayResp> payments = new ConcurrentHashMap<>();
    private final Map<String, PayResp> refunds  = new ConcurrentHashMap<>();

    public record PayReq(Long orderId, String idempotencyKey, BigDecimal amount) {}
    public record PayResp(String status, String bankTxId) {}

    @PostMapping("/payments")
    public ResponseEntity<PayResp> pay(@RequestParam(required = false) String mock,
                                       @RequestBody PayReq req) {
        if (req == null || req.idempotencyKey() == null || req.idempotencyKey().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        // 幂等：已有记录直接返回
        PayResp existed = payments.get(req.idempotencyKey());
        if (existed != null) {
            log.info("Replayed payment idemKey={}, resp={}", req.idempotencyKey(), existed);
            return ResponseEntity.ok(existed);
        }

        // 模拟超时
        if (Objects.equals("timeout", mock)) {
            try { Thread.sleep(8000); } catch (InterruptedException ignored) {}
        }

        PayResp resp;
        if (Objects.equals("fail", mock)) {
            resp = new PayResp("FAILED", null);
        } else {
            resp = new PayResp("SUCCESS", "BK-" + req.orderId());
        }
        payments.put(req.idempotencyKey(), resp);
        log.info("Payment orderId={} amount={} result={}", req.orderId(), req.amount(), resp.status());
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/refunds")
    public ResponseEntity<PayResp> refund(@RequestBody PayReq req) {
        if (req == null || req.idempotencyKey() == null || req.idempotencyKey().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        // 幂等：已有记录直接返回
        PayResp existed = refunds.get(req.idempotencyKey());
        if (existed != null) {
            log.info("Replayed refund idemKey={}, resp={}", req.idempotencyKey(), existed);
            return ResponseEntity.ok(existed);
        }

        PayResp resp = new PayResp("REFUNDED", "RF-" + req.orderId());
        refunds.put(req.idempotencyKey(), resp);
        log.info("Refund orderId={} amount={} result={}", req.orderId(), req.amount(), resp.status());
        return ResponseEntity.ok(resp);
    }
}

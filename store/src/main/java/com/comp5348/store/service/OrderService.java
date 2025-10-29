// service/OrderService.java
package com.comp5348.store.service;

import com.comp5348.store.dto.EmailNotification;
import com.comp5348.store.dto.OrderView;
import com.comp5348.store.dto.RefundRequest;
import com.comp5348.store.model.*;
import com.comp5348.store.repository.*;
import jakarta.transaction.Transactional;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final ProductRepository products;
    private final InventoryService inventory;
    private final BankClient bank;
    private final DeliveryClient delivery;
    private final EmailClient email;
    private final MessagePublisher messagePublisher;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orders, OrderItemRepository orderItems,
                        ProductRepository products, InventoryService inventory,
                        BankClient bank, DeliveryClient delivery, EmailClient email,
                        MessagePublisher messagePublisher, UserRepository userRepository) {
        this.orders = orders; this.orderItems = orderItems; this.products = products;
        this.inventory = inventory; this.bank = bank; this.delivery = delivery; this.email = email;
        this.messagePublisher = messagePublisher; this.userRepository = userRepository;
    }

    @Transactional
    public OrderView placeSingleItem(Long userId, Long productId, int qty, String idemKey, String bankMock) {
        log.info("=== Creating Order ===");
        log.info("UserId: {}, ProductId: {}, Quantity: {}, IdempotencyKey: {}", userId, productId, qty, idemKey);
        
        // 幂等：已有就直接返回
        Optional<Order> existed = orders.findByIdempotencyKey(idemKey);
        if (existed.isPresent()) {
            log.info("Order already exists with idempotency key: {}", idemKey);
            return toView(existed.get());
        }

        var product = products.findById(productId).orElseThrow(
            () -> new IllegalArgumentException("Product not found: " + productId)
        );
        log.info("Product found: {} - {}", product.getId(), product.getName());
        
        // 1) 冻结/扣减库存（单仓）
        WarehouseStock chosen = inventory.reserveSingle(productId, qty);
        log.info("Stock reserved from warehouse: {}", chosen.getWarehouse().getName());

        // 2) 创建订单
        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(qty));
        Order o = new Order();
        o.setUserId(userId);
        o.setStatus("CREATED");
        o.setTotalAmount(total);
        o.setIdempotencyKey(idemKey);
        orders.save(o);
        log.info("Order created with ID: {}, Total: {}", o.getId(), total);

        OrderItem item = new OrderItem();
        item.setOrder(o); item.setProduct(product); item.setQty(qty);
        item.setPriceAtOrder(product.getPrice());
        item.setWarehouseStockId(chosen.getId()); // Store which warehouse stock was reserved
        orderItems.save(item);
        log.info("Order item saved with warehouseStockId: {}", chosen.getId());

        // 3) 支付
        boolean paid = false;
        try {
            log.info("Calling bank payment API...");
            paid = bank.pay(o.getId(), total, idemKey, bankMock);
            log.info("Bank payment result: {}", paid);
        } catch (Exception e) {
            log.error("Bank payment error: {}", e.getMessage(), e);
        }
        if (!paid) {
            // 补偿：回补库存并标记失败 + 邮件
            log.warn("Payment failed, restocking and marking order as FAILED");
            inventory.restock(chosen.getId(), qty);
            o.setStatus("FAILED"); orders.save(o);
            
            // Send email notification via message queue
            String userEmail = getUserEmail(userId);
            EmailNotification emailNotification = new EmailNotification(
                o.getId(), "FAILED", userEmail, "Order Failed", "Bank payment failed"
            );
            messagePublisher.publishEmailNotification(emailNotification);
            return toView(o);
        }

        o.setStatus("PAID"); orders.save(o);
        log.info("Order status updated to PAID");
        
        // Send email notification via message queue
        String userEmail = getUserEmail(userId);
        EmailNotification emailNotification = new EmailNotification(
            o.getId(), "PAID", userEmail, "Payment Success", "Your order is paid"
        );
        messagePublisher.publishEmailNotification(emailNotification);

        // 4) 发运（Delivery 会异步回调推进状态）
        try {
            log.info("Creating shipment...");
            delivery.createShipment(o.getId(), chosen.getWarehouse().getId(), productId, qty);
            log.info("Shipment created successfully");
        } catch (Exception e) {
            log.error("Failed to create shipment: {}", e.getMessage(), e);
        }

        log.info("=== Order creation completed - Order ID: {} ===", o.getId());
        return toView(o);
    }

    public OrderView get(Long id) {
        return orders.findById(id).map(this::toView).orElse(null);
    }

    public java.util.List<OrderView> getAllOrders(Long userId) {
        log.info("Getting orders for userId: {}", userId);
        if (userId != null) {
            var userOrders = orders.findAll().stream()
                .filter(o -> o.getUserId().equals(userId))
                .map(this::toView)
                .collect(java.util.stream.Collectors.toList());
            log.info("Found {} orders for user {}", userOrders.size(), userId);
            return userOrders;
        }
        var allOrders = orders.findAll().stream()
            .map(this::toView)
            .collect(java.util.stream.Collectors.toList());
        log.info("Found {} total orders", allOrders.size());
        return allOrders;
    }

    @Transactional
    public OrderView cancelOrder(Long orderId) {
        Optional<Order> orderOpt = orders.findById(orderId);
        if (orderOpt.isEmpty()) {
            return null;
        }

        Order order = orderOpt.get();
        
        // Can only cancel if not yet fulfilled or delivered
        if (order.getStatus().equals("FULFILLED") || order.getStatus().equals("DELIVERED") || order.getStatus().equals("CANCELLED")) {
            throw new IllegalStateException("Cannot cancel order in status: " + order.getStatus());
        }

        // Find the order items to restock
        var items = orderItems.findAll().stream()
            .filter(item -> item.getOrder().getId().equals(orderId))
            .collect(java.util.stream.Collectors.toList());

        // Restock inventory using exact warehouseStockId
        for (var item : items) {
            if (item.getWarehouseStockId() != null) {
                inventory.restock(item.getWarehouseStockId(), item.getQty());
                log.info("Restocked {} units to warehouseStockId: {}", item.getQty(), item.getWarehouseStockId());
            } else {
                log.warn("No warehouseStockId found for order item, falling back to product-based restocking");
                // Fallback to old method if warehouseStockId is null
                var stocks = inventory.findStocksByProduct(item.getProduct().getId());
                if (!stocks.isEmpty()) {
                    inventory.restock(stocks.get(0).getId(), item.getQty());
                }
            }
        }

        // If payment was made, publish refund request to queue
        if (order.getStatus().equals("PAID") || order.getStatus().equals("FULFILLED")) {
            String refundIdemKey = order.getIdempotencyKey() + "-refund";
            RefundRequest refundRequest = new RefundRequest(
                order.getId(), 
                order.getTotalAmount(), 
                refundIdemKey, 
                order.getUserId()
            );
            messagePublisher.publishRefundRequest(refundRequest);
            log.info("Published refund request for orderId: {}", order.getId());
        }

        order.setStatus("CANCELLED");
        orders.save(order);

        // Send cancellation email notification via message queue
        String userEmail = getUserEmail(order.getUserId());
        EmailNotification emailNotification = new EmailNotification(
            order.getId(), "CANCELLED", userEmail, 
            "Order Cancelled", "Your order has been cancelled"
        );
        messagePublisher.publishEmailNotification(emailNotification);

        return toView(order);
    }

    private OrderView toView(Order o) {
        return new OrderView(o.getId(), o.getStatus(), o.getTotalAmount());
    }

    private String getUserEmail(Long userId) {
        return userRepository.findById(userId)
            .map(User::getEmail)
            .orElse("customer@example.com"); // Fallback email
    }
}

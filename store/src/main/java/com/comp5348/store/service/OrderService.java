package com.comp5348.store.service;

import com.comp5348.store.dto.EmailNotification;
import com.comp5348.store.dto.OrderView;
import com.comp5348.store.dto.RefundRequest;
import com.comp5348.store.dto.WarehouseAllocation;
import com.comp5348.store.model.*;
import com.comp5348.store.repository.*;
import com.comp5348.common.util.EmailMessageTemplate;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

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
        this.orders = orders;
        this.orderItems = orderItems;
        this.products = products;
        this.inventory = inventory;
        this.bank = bank;
        this.delivery = delivery;
        this.email = email;
        this.messagePublisher = messagePublisher;
        this.userRepository = userRepository;
    }

    /**
     * Place a single product order — supports multi-warehouse allocation.
     */
    @Transactional
    public OrderView placeSingleItem(Long userId, Long productId, int qty, String idemKey, String bankMock) throws InterruptedException {
        log.info("=== Creating Order (Multi-Warehouse Support) ===");
        log.info("UserId: {}, ProductId: {}, Quantity: {}, IdempotencyKey: {}", userId, productId, qty, idemKey);

        // Idempotency: if duplicate submission, return the original order
        Optional<Order> existed = orders.findByIdempotencyKey(idemKey);
        if (existed.isPresent()) {
            log.info("Order already exists with idempotency key: {}", idemKey);
            return toView(existed.get());
        }

        var product = products.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));

        log.info("Product found: {} - {}", product.getId(), product.getName());

        // Smart inventory allocation
        List<WarehouseAllocation> allocations;
        try {
            Thread.sleep(3000); // Simulate business delay
            allocations = inventory.reserveStock(productId, qty);
            log.info("Stock allocated from {} warehouse(s)", allocations.size());
        } catch (Exception e) {
            log.error("Stock allocation failed: {}", e.getMessage());
            throw e;
        }

        // Create order
        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(qty));
        Order o = new Order();
        o.setUserId(userId);
        o.setStatus("CREATED");
        o.setTotalAmount(total);
        o.setIdempotencyKey(idemKey);
        orders.save(o);
        log.info("Order created with ID: {}, Total: {}", o.getId(), total);

        // Save OrderItem for each warehouse
        for (WarehouseAllocation allocation : allocations) {
            OrderItem item = new OrderItem();
            item.setOrder(o);
            item.setProduct(product);
            item.setQty(allocation.quantity());
            item.setPriceAtOrder(product.getPrice());
            item.setWarehouseStockId(allocation.warehouseStockId());
            orderItems.save(item);

            log.info("OrderItem created: {} units from warehouse {} (stockId: {})",
                    allocation.quantity(), allocation.warehouseName(), allocation.warehouseStockId());
        }

        // Call bank payment API
        boolean paid = false;
        try {
            log.info("Calling bank payment API for user {} ...", userId);
            paid = bank.pay(userId, o.getId(), total, idemKey, bankMock);
            log.info("Bank payment result: {}", paid);
        } catch (Exception e) {
            log.error("Bank payment error: {}", e.getMessage(), e);
        }

        if (!paid) {
            // Payment failed -> rollback inventory + send email notification
            log.warn("Payment failed, restocking {} warehouse(s) and marking order as FAILED", allocations.size());
            inventory.restockMultiple(allocations);
            o.setStatus("FAILED");
            orders.save(o);

            String userEmail = getUserEmail(userId);
            var emailContent = EmailMessageTemplate.getOrderStatusMessage("FAILED");
            EmailNotification emailNotification = new EmailNotification(
                    o.getId(), "FAILED", userEmail, emailContent.subject(), emailContent.body()
            );
            messagePublisher.publishEmailNotification(emailNotification);

            log.info("Order {} marked as FAILED and notification sent.", o.getId());
            return new OrderView(o.getId(), o.getStatus(), o.getTotalAmount(), allocations);
        }

        // Payment successful -> update status to PAID
        o.setStatus("PAID");
        orders.save(o);
        log.info("Order {} status updated to PAID", o.getId());

        // Email notification to user
        String userEmail = getUserEmail(userId);
        var emailContent = EmailMessageTemplate.getOrderStatusMessage("PAID");
        EmailNotification emailNotification = new EmailNotification(
                o.getId(), "PAID", userEmail, emailContent.subject(), emailContent.body()
        );
        messagePublisher.publishEmailNotification(emailNotification);

        // Shipment task (only for paid orders)
        if ("PAID".equals(o.getStatus())) {
            try {
                log.info("Creating multi-warehouse shipment for PAID order {} ({} warehouse(s))",
                        o.getId(), allocations.size());
                delivery.createMultiWarehouseShipment(o.getId(), allocations, productId);
                log.info("Multi-warehouse shipment created successfully for order {}", o.getId());
            } catch (Exception e) {
                log.error("Failed to create multi-warehouse shipment for order {}: {}", o.getId(), e.getMessage(), e);
            }
        } else {
            log.warn("Skipping shipment creation for non-PAID order {} (current status: {})",
                    o.getId(), o.getStatus());
        }

        log.info("=== Order creation completed - Order ID: {}, Warehouses: {} ===",
                o.getId(), allocations.size());

        // return the order view with the allocations
        return new OrderView(o.getId(), o.getStatus(), o.getTotalAmount(), allocations);
    }

    /**
     * Retrieve single order
     */
    public OrderView get(Long id) {
        return orders.findById(id).map(this::toView).orElse(null);
    }

    /**
     * Retrieve all orders (optionally by userId)
     * Orders are sorted by ID in descending order (newest first)
     */
    public List<OrderView> getAllOrders(Long userId) {
        log.info("Getting orders for userId: {}", userId);
        if (userId != null) {
            var userOrders = orders.findAll().stream()
                    .filter(o -> o.getUserId().equals(userId))
                    .sorted((o1, o2) -> Long.compare(o2.getId(), o1.getId())) // Sort by ID descending (newest first)
                    .map(this::toView)
                    .collect(Collectors.toList());
            log.info("Found {} orders for user {}", userOrders.size(), userId);
            return userOrders;
        }
        var allOrders = orders.findAll().stream()
                .sorted((o1, o2) -> Long.compare(o2.getId(), o1.getId())) // Sort by ID descending (newest first)
                .map(this::toView)
                .collect(Collectors.toList());
        log.info("Found {} total orders", allOrders.size());
        return allOrders;
    }

    /**
     * Cancel order with full restock and refund
     */
    @Transactional
    public OrderView cancelOrder(Long orderId) {
        log.info("=== Cancelling Order {} ===", orderId);
        Optional<Order> orderOpt = orders.findById(orderId);
        if (orderOpt.isEmpty()) {
            log.warn("Order {} not found", orderId);
            return null;
        }

        Order order = orderOpt.get();

        if (order.getStatus().equals("FULFILLED")
                || order.getStatus().equals("DELIVERED")
                || order.getStatus().equals("CANCELLED")) {
            log.error("Cannot cancel order {} in status: {}", orderId, order.getStatus());
            throw new IllegalStateException("Cannot cancel order in status: " + order.getStatus());
        }

        var items = orderItems.findAll().stream()
                .filter(item -> item.getOrder().getId().equals(orderId))
                .collect(Collectors.toList());
        log.info("Found {} order items to restock", items.size());

        for (var item : items) {
            if (item.getWarehouseStockId() != null) {
                inventory.restock(item.getWarehouseStockId(), item.getQty());
                log.info("Restocked {} units to warehouseStockId: {}", item.getQty(), item.getWarehouseStockId());
            } else {
                log.warn("No warehouseStockId found for order item {}, cannot restock", item.getId());
            }
        }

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
        log.info("Order {} status updated to CANCELLED", orderId);

        String userEmail = getUserEmail(order.getUserId());
        var emailContent = EmailMessageTemplate.getOrderStatusMessage("CANCELLED");
        EmailNotification emailNotification = new EmailNotification(
                order.getId(), "CANCELLED", userEmail,
                emailContent.subject(), emailContent.body()
        );
        messagePublisher.publishEmailNotification(emailNotification);

        log.info("=== Order cancellation completed - Order ID: {} ===", orderId);
        return new OrderView(order.getId(), order.getStatus(), order.getTotalAmount(), null);
    }

    // Helper methods
    private OrderView toView(Order o) {
        return new OrderView(o.getId(), o.getStatus(), o.getTotalAmount(), null);
    }

    private String getUserEmail(Long userId) {
        return userRepository.findById(userId)
                .map(User::getEmail)
                .orElse("customer@example.com");
    }
}

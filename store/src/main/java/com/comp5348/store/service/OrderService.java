// service/OrderService.java
package com.comp5348.store.service;

import com.comp5348.store.dto.OrderView;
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

    public OrderService(OrderRepository orders, OrderItemRepository orderItems,
                        ProductRepository products, InventoryService inventory,
                        BankClient bank, DeliveryClient delivery, EmailClient email) {
        this.orders = orders; this.orderItems = orderItems; this.products = products;
        this.inventory = inventory; this.bank = bank; this.delivery = delivery; this.email = email;
    }

    @Transactional
    public OrderView placeSingleItem(Long userId, Long productId, int qty, String idemKey, String bankMock) {
        // 幂等：已有就直接返回
        Optional<Order> existed = orders.findByIdempotencyKey(idemKey);
        if (existed.isPresent()) return toView(existed.get());

        var product = products.findById(productId).orElseThrow();
        // 1) 冻结/扣减库存（单仓）
        WarehouseStock chosen = inventory.reserveSingle(productId, qty);

        // 2) 创建订单
        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(qty));
        Order o = new Order();
        o.setUserId(userId);
        o.setStatus("CREATED");
        o.setTotalAmount(total);
        o.setIdempotencyKey(idemKey);
        orders.save(o);

        OrderItem item = new OrderItem();
        item.setOrder(o); item.setProduct(product); item.setQty(qty);
        item.setPriceAtOrder(product.getPrice());
        orderItems.save(item);

        // 3) 支付
        boolean paid = false;
        try {
            paid = bank.pay(o.getId(), total, idemKey, bankMock);
        } catch (Exception e) {
            log.warn("Bank timeout/err: {}", e.getMessage());
        }
        if (!paid) {
            // 补偿：回补库存并标记失败 + 邮件
            inventory.restock(chosen.getId(), qty);
            o.setStatus("FAILED"); orders.save(o);
            email.send(o.getId(),"FAILED","customer@example.com","Order Failed","Bank payment failed");
            return toView(o);
        }

        o.setStatus("PAID"); orders.save(o);
        email.send(o.getId(),"PAID","customer@example.com","Payment Success","Your order is paid");

        // 4) 发运（Delivery 会异步回调推进状态）
        delivery.createShipment(o.getId(), chosen.getWarehouse().getId(), productId, qty);

        return toView(o);
    }

    public OrderView get(Long id) {
        return orders.findById(id).map(this::toView).orElse(null);
    }

    public java.util.List<OrderView> getAllOrders(Long userId) {
        if (userId != null) {
            return orders.findAll().stream()
                .filter(o -> o.getUserId().equals(userId))
                .map(this::toView)
                .collect(java.util.stream.Collectors.toList());
        }
        return orders.findAll().stream()
            .map(this::toView)
            .collect(java.util.stream.Collectors.toList());
    }

    @Transactional
    public OrderView cancelOrder(Long orderId) {
        Optional<Order> orderOpt = orders.findById(orderId);
        if (orderOpt.isEmpty()) {
            return null;
        }

        Order order = orderOpt.get();
        
        // Can only cancel if not yet delivered
        if (order.getStatus().equals("DELIVERED") || order.getStatus().equals("CANCELLED")) {
            throw new IllegalStateException("Cannot cancel order in status: " + order.getStatus());
        }

        // Find the order items to restock
        var items = orderItems.findAll().stream()
            .filter(item -> item.getOrder().getId().equals(orderId))
            .collect(java.util.stream.Collectors.toList());

        // Restock inventory
        for (var item : items) {
            // Find the stock that was reserved
            var stocks = inventory.findStocksByProduct(item.getProduct().getId());
            if (!stocks.isEmpty()) {
                inventory.restock(stocks.get(0).getId(), item.getQty());
            }
        }

        // If payment was made, refund
        if (order.getStatus().equals("PAID") || order.getStatus().equals("FULFILLED")) {
            try {
                bank.refund(order.getId(), order.getTotalAmount(), order.getIdempotencyKey() + "-refund");
                email.send(order.getId(), "REFUNDED", "customer@example.com", 
                    "Order Cancelled", "Your payment has been refunded");
            } catch (Exception e) {
                log.warn("Refund failed: {}", e.getMessage());
            }
        }

        order.setStatus("CANCELLED");
        orders.save(order);

        email.send(order.getId(), "CANCELLED", "customer@example.com", 
            "Order Cancelled", "Your order has been cancelled");

        return toView(order);
    }

    private OrderView toView(Order o) {
        return new OrderView(o.getId(), o.getStatus(), o.getTotalAmount());
    }
}

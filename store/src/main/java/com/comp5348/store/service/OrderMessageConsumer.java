package com.comp5348.store.service;

import com.comp5348.store.config.RabbitMQConfig;
import com.comp5348.store.dto.EmailMessage;
import com.comp5348.store.dto.OrderMessage;
import com.comp5348.store.dto.WarehouseAllocation;
import com.comp5348.store.model.Order;
import com.comp5348.store.model.OrderItem;
import com.comp5348.store.model.Product;
import com.comp5348.store.repository.OrderItemRepository;
import com.comp5348.store.repository.OrderRepository;
import com.comp5348.store.repository.ProductRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * 订单消息消费者 - 异步处理订单创建
 */
@Service
public class OrderMessageConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderMessageConsumer.class);

    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final ProductRepository products;
    private final InventoryService inventory;
    private final BankClient bank;
    private final DeliveryClient delivery;
    private final RabbitMQProducer mqProducer;

    public OrderMessageConsumer(OrderRepository orders, OrderItemRepository orderItems,
                                ProductRepository products, InventoryService inventory,
                                BankClient bank, DeliveryClient delivery,
                                RabbitMQProducer mqProducer) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.products = products;
        this.inventory = inventory;
        this.bank = bank;
        this.delivery = delivery;
        this.mqProducer = mqProducer;
    }

    @RabbitListener(queues = RabbitMQConfig.ORDER_QUEUE)
    @Transactional
    public void processOrder(OrderMessage message) {
        log.info("======================================");
        log.info("=== Processing Order from Queue ===");
        log.info("UserId: {}, ProductId: {}, Quantity: {}", 
            message.userId(), message.productId(), message.quantity());
        log.info("======================================");

        try {
            // 1. 幂等性检查
            Optional<Order> existed = orders.findByIdempotencyKey(message.idempotencyKey());
            if (existed.isPresent()) {
                log.info("Order already processed with idempotency key: {}", 
                    message.idempotencyKey());
                return;
            }

            // 2. 获取产品信息
            Product product = products.findById(message.productId())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Product not found: " + message.productId()));
            log.info("Product found: {} - ${}", product.getName(), product.getPrice());

            // 3. 智能库存分配（支持多仓库）
            List<WarehouseAllocation> allocations = inventory.reserveStock(
                message.productId(), 
                message.quantity()
            );
            log.info("Stock reserved from {} warehouse(s)", allocations.size());

            // 4. 创建订单
            BigDecimal total = product.getPrice().multiply(
                BigDecimal.valueOf(message.quantity())
            );
            Order order = new Order();
            order.setUserId(message.userId());
            order.setStatus("CREATED");
            order.setTotalAmount(total);
            order.setIdempotencyKey(message.idempotencyKey());
            orders.save(order);
            log.info("Order created with ID: {}, Total: ${}", order.getId(), total);

            // 5. 创建订单明细
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQty(message.quantity());
            item.setPriceAtOrder(product.getPrice());
            orderItems.save(item);
            log.info("Order item saved");

            // 6. 银行支付
            boolean paid = false;
            try {
                log.info("Calling bank payment API...");
                paid = bank.pay(order.getId(), total, 
                    message.idempotencyKey(), message.bankMock());
                log.info("Bank payment result: {}", paid);
            } catch (Exception e) {
                log.error("Bank payment error: {}", e.getMessage(), e);
            }

            if (!paid) {
                // 支付失败：回滚库存
                log.warn("Payment failed, restocking inventory");
                inventory.restockMultiple(allocations);
                order.setStatus("FAILED");
                orders.save(order);
                
                // 发送失败邮件（通过队列）
                mqProducer.sendEmailMessage(new EmailMessage(
                    order.getId(),
                    "FAILED",
                    "customer@example.com",
                    "Order Failed",
                    "Your order #" + order.getId() + " failed due to payment error."
                ));
                
                log.error("Order processing failed - payment error");
                return;
            }

            // 7. 支付成功，更新状态
            order.setStatus("PAID");
            orders.save(order);
            log.info("Order status updated to PAID");

            // 发送支付成功邮件
            mqProducer.sendEmailMessage(new EmailMessage(
                order.getId(),
                "PAID",
                "customer@example.com",
                "Payment Successful",
                "Your order #" + order.getId() + " has been paid successfully."
            ));

            // 8. 创建配送请求（为每个仓库创建配送）
            for (WarehouseAllocation allocation : allocations) {
                try {
                    log.info("Creating shipment for warehouse: {} ({} units)",
                        allocation.warehouseName(), allocation.quantity());
                    delivery.createShipment(
                        order.getId(),
                        allocation.warehouseId(),
                        message.productId(),
                        allocation.quantity()
                    );
                    log.info("Shipment created successfully for warehouse: {}", 
                        allocation.warehouseName());
                } catch (Exception e) {
                    log.error("Failed to create shipment for warehouse {}: {}", 
                        allocation.warehouseName(), e.getMessage());
                    // 继续处理其他仓库的配送
                }
            }

            log.info("======================================");
            log.info("=== Order Processing Completed ===");
            log.info("Order ID: {}, Warehouses: {}", order.getId(), allocations.size());
            log.info("======================================");

        } catch (Exception e) {
            log.error("Failed to process order: {}", e.getMessage(), e);
            throw new RuntimeException("Order processing failed", e);
        }
    }
}



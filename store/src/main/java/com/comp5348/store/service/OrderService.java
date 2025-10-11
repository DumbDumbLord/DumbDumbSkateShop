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

    private OrderView toView(Order o) {
        return new OrderView(o.getId(), o.getStatus(), o.getTotalAmount());
    }
}

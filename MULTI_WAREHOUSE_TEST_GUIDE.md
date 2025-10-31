# 多仓库 + 消息队列 测试指南

## ✅ 实现功能总结

### 1. 多仓库智能分配
- **单仓库优先**：如果单个仓库库存充足，直接从该仓库分配
- **多仓库组合**：如果单仓库不足，自动从多个仓库组合分配
- **贪心算法**：按库存量降序分配，优先使用库存最多的仓库
- **多仓库回滚**：订单取消时，准确恢复每个仓库的库存

### 2. RabbitMQ 消息队列
- **退款异步处理**：订单取消 → Bank 处理退款 → Email 通知
- **邮件异步发送**：所有邮件通知通过消息队列发送
- **死信队列（DLQ）**：邮件发送失败进入 DLQ
- **幂等性保证**：使用 idempotencyKey 防止重复处理

---

## 🚀 准备工作

### 1. 启动 RabbitMQ

**使用 Docker：**
```powershell
docker run -d --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  rabbitmq:3-management
```

**访问管理界面：**
- URL: http://localhost:15672
- 用户名: guest
- 密码: guest

**验证队列：**
启动服务后，在管理界面检查是否创建了以下队列：
- `refund-request-queue`
- `email-notification-queue`
- `email-notification-dlq`

---

### 2. 启动所有服务

**终端 1 - Store:**
```powershell
.\gradlew :store:bootRun
```

**终端 2 - Bank:**
```powershell
.\gradlew :bank:bootRun
```

**终端 3 - Delivery:**
```powershell
.\gradlew :delivery:bootRun
```

**终端 4 - Email:**
```powershell
.\gradlew :email:bootRun
```

**终端 5 - Frontend:**
```powershell
cd store-frontend
npm start
```

---

## 🧪 测试用例

### 测试 1：单仓库充足场景

**前置条件：** 
确保某个仓库对某个产品有充足库存（例如：Warehouse A 有 Product 1 库存 100）

**步骤：**
1. 登录为 `customer` / `COMP5348`
2. 选择 Product 1，数量输入 5
3. 点击 "Order" → "Place Order"

**预期结果：**
```
Store 日志：
✅ Stock allocated from 1 warehouse(s)
✅ Single warehouse allocation successful
OrderItem created: 5 units from warehouse Warehouse A
✅ Multi-warehouse shipment created successfully
  - Warehouse: Warehouse A (5 units)
=== Order creation completed - Order ID: 1, Warehouses: 1 ===
```

**数据库验证：**
```sql
-- 查看订单项（应该只有1条）
SELECT * FROM order_item WHERE order_id = 1;

-- 查看库存扣减
SELECT w.name, ws.qty 
FROM warehouse_stock ws
JOIN warehouse w ON ws.warehouse_id = w.id
WHERE ws.product_id = 1;

-- 查看配送记录（1个 shipment，1个 shipment_item）
SELECT * FROM shipment WHERE order_id = 1;
SELECT * FROM shipment_item WHERE shipment_id = ?;
```

---

### 测试 2：单仓库不足，多仓库组合

**前置条件：** 
设置库存使得单个仓库不足，但总库存充足：
```sql
-- 假设 Product 1
UPDATE warehouse_stock SET qty = 3 WHERE warehouse_id = 1 AND product_id = 1;
UPDATE warehouse_stock SET qty = 5 WHERE warehouse_id = 2 AND product_id = 1;
UPDATE warehouse_stock SET qty = 7 WHERE warehouse_id = 3 AND product_id = 1;
```

**步骤：**
1. 登录为 `customer`
2. 选择 Product 1，数量输入 10
3. 点击 "Order" → "Place Order"

**预期结果：**
```
Store 日志：
Attempting to reserve 10 units of product 1
Single warehouse insufficient, attempting multiple warehouse allocation...
Allocated 7 units from warehouse: Warehouse C (remaining: 0)
Allocated 3 units from warehouse: Warehouse B (remaining: 2)
✅ Multiple warehouse allocation successful: 2 warehouses used
✅ Stock allocated from 2 warehouse(s)

OrderItem created: 7 units from warehouse Warehouse C (stockId: 3)
OrderItem created: 3 units from warehouse Warehouse B (stockId: 2)

✅ Multi-warehouse shipment created successfully
  - Warehouse: Warehouse C (7 units)
  - Warehouse: Warehouse B (3 units)
=== Order creation completed - Order ID: 2, Warehouses: 2 ===
```

**数据库验证：**
```sql
-- 应该有2条 order_item
SELECT oi.qty, w.name 
FROM order_item oi
JOIN warehouse_stock ws ON oi.warehouse_stock_id = ws.id
JOIN warehouse w ON ws.warehouse_id = w.id
WHERE oi.order_id = 2;

-- 结果应该显示：
-- qty | name
-- 7   | Warehouse C
-- 3   | Warehouse B

-- 查看配送记录（1个 shipment，2个 shipment_item）
SELECT * FROM shipment WHERE order_id = 2;
SELECT si.qty, si.warehouse_id 
FROM shipment_item si
WHERE shipment_id = ?;
```

---

### 测试 3：库存完全不足

**前置条件：**
```sql
-- 总库存少于需求
UPDATE warehouse_stock SET qty = 2 WHERE product_id = 1;
```

**步骤：**
1. 尝试订购 Product 1，数量 20

**预期结果：**
```
Store 日志：
❌ Insufficient total stock: need 20, available 6

前端显示：
"Insufficient stock: need 20, available 6"
```

---

### 测试 4：订单取消 - 多仓库回滚

**前置条件：** 
完成测试 2，有一个从 2 个仓库分配的订单

**步骤：**
1. 在 "My Orders" 找到 Order #2
2. 点击 "Cancel"

**预期结果：**
```
Store 日志：
=== Cancelling Order 2 ===
Found 2 order items to restock
Restocking 2 warehouse(s)
Restocked 7 units to warehouse: Warehouse C (new quantity: 7)
Restocked 3 units to warehouse: Warehouse B (new quantity: 5)
✅ Restock complete
Published refund request for orderId: 2
Order 2 status updated to CANCELLED
```

**Bank 日志：**
```
Processing refund request for orderId: 2, amount: XXX
Refund processed successfully for orderId: 2, status: SUCCESS
Published refund success email for orderId: 2
```

**Email 日志：**
```
Processing email notification for orderId: 2, type: CANCELLED
Email processed successfully for orderId: 2

Processing email notification for orderId: 2, type: REFUNDED
Email processed successfully for orderId: 2
```

**数据库验证：**
```sql
-- 订单状态
SELECT status FROM orders WHERE id = 2;  -- CANCELLED

-- 库存恢复
SELECT w.name, ws.qty 
FROM warehouse_stock ws
JOIN warehouse w ON ws.warehouse_id = w.id
WHERE ws.product_id = 1;
-- 应该恢复到取消前的数量

-- 退款记录
SELECT * FROM payment_txn 
WHERE reference_id LIKE 'ORDER-2%' 
ORDER BY created_at DESC;
-- 应该有 TRANSFER 和 REFUND 两条记录
```

---

### 测试 5：RabbitMQ 消息队列监控

**步骤：**
1. 打开 RabbitMQ 管理界面：http://localhost:15672
2. 进入 "Queues" 标签
3. 观察队列状态

**预期结果：**

**正常情况：**
```
refund-request-queue:        Ready: 0, Unacked: 0
email-notification-queue:    Ready: 0, Unacked: 0
email-notification-dlq:      Total: 0
```

**测试中：**
```
创建订单时：
email-notification-queue: Ready: +1 (PAID 邮件)

取消订单时：
refund-request-queue: Ready: +1 (退款请求)
email-notification-queue: Ready: +2 (CANCELLED + REFUNDED 邮件)
```

**验证消息流：**
1. 点击队列名称
2. 展开 "Get messages"
3. 点击 "Get Message(s)" 查看消息内容（注意：这会消费消息）

---

### 测试 6：幂等性验证

**使用 Postman 测试：**

```bash
POST http://localhost:8080/api/orders
Headers:
  Content-Type: application/json
  X-User-Id: 1
Body:
{
  "productId": 1,
  "quantity": 5,
  "idempotencyKey": "test-idempotent-001"
}
```

**第一次请求：**
- 返回 200，创建新订单
- 扣减库存

**第二次请求（相同 idempotencyKey）：**
- 返回 200，返回相同订单信息
- **不会**重复扣减库存
- 日志显示：`Order already exists with idempotency key: test-idempotent-001`

---

## 📊 完整测试流程

### 场景 A：正常订单流程（多仓库）

1. **下单** → 从 2 个仓库分配
2. **支付** → Bank 扣款成功
3. **邮件** → 收到 "Payment Success"（通过 RabbitMQ）
4. **配送** → DeliveryCo 创建多仓库取货任务
5. **状态更新** → REQUESTED → PICKUP → IN_TRANSIT → DELIVERED
6. **邮件通知** → 每次状态变化发送邮件（通过 RabbitMQ）

### 场景 B：订单取消（多仓库回滚）

1. **取消订单** → 触发多仓库库存回滚
2. **退款请求** → 发送到 RabbitMQ `refund-request-queue`
3. **Bank 处理** → 消费退款请求，执行退款
4. **退款成功** → Bank 发送邮件通知到 RabbitMQ
5. **邮件发送** → Email 服务消费邮件队列，发送邮件
6. **取消邮件** → Store 发送取消通知邮件

---

## 🔍 日志监控关键字

### Store 日志
```
✅ Single warehouse allocation successful
✅ Multiple warehouse allocation successful: X warehouses used
OrderItem created: X units from warehouse Y
✅ Multi-warehouse shipment created successfully
Published refund request for orderId: X
Restocking X warehouse(s)
✅ Restock complete
```

### Bank 日志
```
Processing refund request for orderId: X
Refund processed successfully
Published refund success email
```

### Email 日志
```
Processing email notification for orderId: X, type: PAID
Processing email notification for orderId: X, type: CANCELLED
Processing email notification for orderId: X, type: REFUNDED
Email processed successfully
```

### Delivery 日志
```
Created shipment X for order Y
Callback sent to Store for shipment X status PICKUP
Callback sent to Store for shipment X status DELIVERED
```

---

## ✅ 验收清单

- [ ] 单仓库充足时，从单仓库分配
- [ ] 单仓库不足时，自动多仓库组合分配
- [ ] 总库存不足时，正确拒绝订单
- [ ] 订单取消时，多仓库库存正确回滚
- [ ] 退款请求通过 RabbitMQ 异步处理
- [ ] 所有邮件通过 RabbitMQ 异步发送
- [ ] RabbitMQ 队列正常工作，无积压
- [ ] 死信队列（DLQ）配置正常
- [ ] 幂等性：相同 key 不会重复处理
- [ ] 一个订单对应一个 Shipment，包含多个 ShipmentItem
- [ ] 配送状态正确更新（REQUESTED → DELIVERED）
- [ ] 数据库记录一致性（order_item, warehouse_stock, shipment）

---

## 🎯 作业要求对照

| 要求 | 实现 | 文件 |
|------|------|------|
| 多仓库智能分配 | ✅ | `InventoryService.java` |
| 单仓不足→多仓组合 | ✅ | `reserveStock()`, `reserveFromMultiple()` |
| 消息队列（退款） | ✅ | `RabbitMQConfig.java`, `RefundConsumer.java` |
| 消息队列（邮件） | ✅ | `EmailConsumer.java` |
| 异步消息处理 | ✅ | `MessagePublisher.java` |
| 订单取消回滚 | ✅ | `cancelOrder()`, `restockMultiple()` |
| 幂等性支持 | ✅ | `idempotencyKey` |
| DeliveryCo 多仓取货 | ✅ | `createMultiWarehouseShipment()` |
| Bank 集成 | ✅ | `BankClient.java` |
| Email 集成 | ✅ | `EmailClient.java` |

---

## 💡 调试技巧

### 1. 重置测试数据
```sql
-- 清空订单
DELETE FROM order_item;
DELETE FROM orders;

-- 重置库存
UPDATE warehouse_stock SET qty = 50;

-- 清空配送记录
DELETE FROM shipment_event;
DELETE FROM shipment_item;
DELETE FROM shipment;

-- 清空支付记录
DELETE FROM payment_txn;
```

### 2. 查看 RabbitMQ 消息积压
如果队列有积压，检查：
- Email/Bank 服务是否运行
- 是否有消费者连接（Consumers 列）
- 日志中是否有异常

### 3. 模拟慢处理
修改 `application.yml`：
```yaml
# Bank 服务
bank:
  processing-delay-ms: 2000  # 2秒延迟

# Email 服务  
email:
  send-delay-ms: 1000  # 1秒延迟
```

---

## 🎉 恭喜！

如果所有测试通过，您的系统已经实现：
- ✅ 多仓库智能分配
- ✅ RabbitMQ 消息队列
- ✅ 异步消息处理
- ✅ 容错和补偿逻辑
- ✅ 完整的订单生命周期管理

**满足所有作业要求！** 🎊


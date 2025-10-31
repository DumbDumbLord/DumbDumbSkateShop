# 测试指南

## 🚀 启动服务

### 1. 启动后端服务（需要4个终端）

```powershell
# 终端 1 - Store
.\gradlew :store:bootRun

# 终端 2 - Bank  
.\gradlew :bank:bootRun

# 终端 3 - Delivery
.\gradlew :delivery:bootRun

# 终端 4 - Email
.\gradlew :email:bootRun
```

### 2. 启动前端

```powershell
# 终端 5
cd store-frontend
npm start
```

---

## 🧪 测试用例

### 测试 1：用户注册和登录

**步骤：**
1. 打开 http://localhost:3000
2. 点击 "Register" 注册新用户
   - Username: testuser
   - Email: test@example.com
   - Password: Test123
3. 登录

**预期结果：** 成功进入用户仪表板

---

### 测试 2：快速登录（预设用户）

**用户账户：**
- Username: `customer`
- Password: `COMP5348`

**管理员账户：**
- Username: `admin`
- Password: `admin123`

**步骤：** 点击 "Quick Login as User/Admin"

---

### 测试 3：下单流程（成功场景）

**前置条件：** 以 customer 身份登录

**步骤：**
1. 在 "Products" 页面选择商品
2. 输入数量（例如：2）
3. 点击 "Order"
4. 点击 "Place Order"

**预期结果：**
- ✅ 订单状态变为 "PAYMENT_SUCCESS"
- ✅ Email 终端显示发送邮件
- ✅ 几秒后状态更新为 "PICKED_UP" → "IN_TRANSIT" → "DELIVERED"
- ✅ 每次状态变化都发送邮件

**观察后端日志：**
```
Store: Order created with ID: 1
Bank: Payment successful
Delivery: Shipment created
Email: Sending email to...
```

---

### 测试 4：库存不足场景

**步骤：**
1. 查看产品的库存数量（在数据库或前端）
2. 尝试订购超过库存的数量

**预期结果：**
- ❌ 显示错误："Insufficient stock"
- ✅ 订单未创建

---

### 测试 5：取消订单

**前置条件：** 
- 有一个状态为 "CREATED" 或 "PAYMENT_SUCCESS" 的订单
- 订单未发货（状态不是 PICKED_UP 或之后）

**步骤：**
1. 在 "My Orders" 找到订单
2. 点击 "Cancel"

**预期结果：**
- ✅ 订单状态变为 "CANCELLED"
- ✅ 库存恢复
- ✅ 如果已支付，Bank 退款
- ✅ 收到取消确认邮件

**SQL 验证：**
```sql
-- 检查库存是否恢复
SELECT * FROM warehouse_stock WHERE product_id = ?;

-- 检查退款记录
SELECT * FROM payment_txn WHERE reference_id = 'ORDER-xxx' AND tx_type = 'REFUND';
```

---

### 测试 6：支付失败场景

**步骤：**
1. 修改订单金额为负数或极大值（通过 Postman 测试）

```bash
POST http://localhost:8080/api/orders
{
  "productId": 1,
  "quantity": 999999,
  "idempotencyKey": "test-fail-123"
}
```

**预期结果：**
- ❌ 订单状态变为 "CANCELLED"
- ✅ 库存回滚
- ✅ 收到失败通知邮件

---

### 测试 7：幂等性测试

**步骤：**
1. 使用相同的 idempotencyKey 创建两次订单

```bash
# 第一次
POST http://localhost:8080/api/orders
{
  "productId": 1,
  "quantity": 1,
  "idempotencyKey": "idempotent-test-001"
}

# 第二次（相同 key）
POST http://localhost:8080/api/orders
{
  "productId": 1,
  "quantity": 1,
  "idempotencyKey": "idempotent-test-001"
}
```

**预期结果：**
- ✅ 返回相同的订单信息
- ✅ 只创建一个订单
- ✅ 库存只扣减一次

---

## 🗄️ 数据库验证

```sql
-- 查看所有订单
SELECT * FROM orders ORDER BY created_at DESC;

-- 查看订单详情
SELECT o.id, o.status, o.total_amount, oi.qty, p.name, w.name as warehouse
FROM orders o
JOIN order_item oi ON o.id = oi.order_id
JOIN product p ON oi.product_id = p.id
JOIN warehouse_stock ws ON oi.warehouse_stock_id = ws.id
JOIN warehouse w ON ws.warehouse_id = w.id;

-- 查看库存
SELECT w.name, p.name, ws.qty 
FROM warehouse_stock ws
JOIN warehouse w ON ws.warehouse_id = w.id
JOIN product p ON ws.product_id = p.id;

-- 查看配送记录
SELECT * FROM shipment ORDER BY created_at DESC;

-- 查看支付记录
SELECT * FROM payment_txn ORDER BY created_at DESC;
```

---

## ⚠️ 常见问题

### 问题 1：服务启动失败
**解决：**
```powershell
# 清理并重新构建
.\gradlew clean build

# 检查端口占用
netstat -ano | findstr :8080
netstat -ano | findstr :8081
```

### 问题 2：前端无法连接后端
**检查：**
- Store 服务是否运行在 http://localhost:8080
- 浏览器控制台是否有 CORS 错误
- application.yml 中是否配置了 CORS

### 问题 3：订单状态不更新
**原因：** DeliveryCo 的定时任务可能未触发

**解决：**
```sql
-- 手动更新状态测试
UPDATE shipment SET status = 'PICKED_UP' WHERE id = ?;
```

---

## 🔍 监控日志

观察每个服务的日志输出：

**Store 日志关键字：**
- `=== Creating Order ===`
- `Stock reserved from warehouse`
- `Payment successful`
- `Delivery request sent`

**Bank 日志关键字：**
- `POST /api/payment/transfer`
- `Payment successful`

**Delivery 日志关键字：**
- `POST /api/shipments`
- `Updating shipment status`

**Email 日志关键字：**
- `Sending email`
- `Subject:`

---

## 📈 性能测试（可选）

使用 JMeter 或 Postman Collection Runner：

1. 并发创建 50 个订单
2. 观察系统响应时间
3. 检查数据一致性

---

## ✅ 测试检查清单

- [ ] 用户可以注册和登录
- [ ] 可以浏览产品列表
- [ ] 可以成功下单（库存充足）
- [ ] 订单状态正确更新（CREATED → PAYMENT_SUCCESS → PICKED_UP → DELIVERED）
- [ ] 收到所有阶段的邮件通知
- [ ] 库存正确扣减
- [ ] 可以取消未发货订单
- [ ] 取消订单后库存恢复
- [ ] 取消订单后退款成功
- [ ] 库存不足时订单失败
- [ ] 幂等性：相同 key 不会重复创建订单
- [ ] 管理员可以管理仓库和库存


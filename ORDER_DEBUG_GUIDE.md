# 🛒 订单创建调试指南

## 问题：创建订单后没有显示

### 完整的订单创建流程

当你点击 "Place Order" 按钮时，会发生以下步骤：

```
前端 → 后端 → 检查库存 → 创建订单 → 银行支付 → 发货 → 邮件通知 → 返回前端 → 刷新订单列表
```

## 🔍 诊断步骤

### 步骤1: 检查浏览器控制台

1. 打开浏览器开发工具 (F12)
2. 切换到 **Console** 标签
3. 点击 "Place Order" 按钮
4. 观察输出：

**成功的输出应该是：**
```
Placing order: {productId: 1, quantity: 1, userId: 1}
Order created: {orderId: 1, status: "PAID", totalAmount: 199.99}
Loading orders for user: 1
Orders loaded: [{orderId: 1, status: "PAID", totalAmount: 199.99}]
```

**如果看到错误：**
```
Failed to place order: Network Error
```
→ 后端未运行或连接失败

```
Failed to place order: Request failed with status code 400
```
→ 请求参数错误或库存不足

### 步骤2: 检查后端日志

在后端控制台，应该能看到：

```
=== Creating Order ===
UserId: 1, ProductId: 1, Quantity: 1, IdempotencyKey: order-xxxxx
Product found: 1 - Professional Skateboard
Stock reserved from warehouse: Sydney Warehouse
Order created with ID: 1, Total: 199.99
Order item saved
Calling bank payment API...
Bank payment result: true
Order status updated to PAID
Creating shipment...
Shipment created successfully
=== Order creation completed - Order ID: 1 ===
Getting orders for userId: 1
Found 1 orders for user 1
```

**如果看到：**
```
No stock available
```
→ 库存不足，需要检查warehouse_stock表

```
Bank payment error: ...
```
→ Bank服务未运行或连接失败

### 步骤3: 检查Network标签

1. 在浏览器 F12 → **Network** 标签
2. 点击 "Place Order"
3. 查找 `/api/orders` 请求
4. 查看：
   - **Request Headers**: 应该包含 `X-User-Id: 1` 和 `Idempotency-Key`
   - **Response**: 应该返回 200 状态码
   - **Response Body**: 应该包含订单信息

## 🔧 常见问题和解决方案

### 问题1: 点击按钮没有反应

**检查：**
1. 浏览器控制台有没有JavaScript错误
2. 按钮是否处于loading状态（禁用）

**解决：**
- 刷新页面重试
- 清除localStorage: `localStorage.clear()` 然后重新登录

### 问题2: 显示"Failed to place order"

**可能原因A: 库存不足**

检查数据库：
```sql
-- 查看所有库存
SELECT 
  w.name as warehouse,
  p.name as product,
  ws.quantity
FROM store.warehouse_stock ws
JOIN store.warehouse w ON ws.warehouse_id = w.id
JOIN store.product p ON ws.product_id = p.id
ORDER BY p.id, w.id;
```

如果库存为0或不足：
```sql
-- 补充库存
UPDATE store.warehouse_stock 
SET quantity = 100 
WHERE product_id = 1;
```

**可能原因B: Bank服务未运行**

启动Bank服务：
```powershell
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :bank:bootRun
```

验证Bank服务：
```bash
curl http://localhost:8081/api/payments
```

**可能原因C: 后端报错**

查看后端日志，找到错误信息。

### 问题3: 订单创建成功但列表不显示

**原因：** userId 不匹配

**检查：**
```javascript
// 在浏览器控制台执行
const user = JSON.parse(localStorage.getItem('user'));
console.log('Current user:', user);

// 获取订单
fetch('http://localhost:8080/api/orders?userId=' + user.userId)
  .then(r => r.json())
  .then(console.log);
```

**验证数据库中的订单：**
```sql
-- 查看所有订单
SELECT id, user_id, status, total_amount, created_at 
FROM store.orders 
ORDER BY created_at DESC 
LIMIT 5;

-- 查看特定用户的订单
SELECT * FROM store.orders WHERE user_id = 1;
```

### 问题4: 订单状态是FAILED

**原因：** 银行支付失败

**检查：**
1. Bank服务是否运行在 http://localhost:8081
2. 后端日志中的支付错误信息

**解决：**
```powershell
# 启动Bank服务
.\gradlew :bank:bootRun
```

## 🧪 手动测试订单创建

### 使用浏览器控制台

```javascript
// 1. 先登录
fetch('http://localhost:8080/api/auth/login', {
  method: 'POST',
  headers: {'Content-Type': 'application/json'},
  body: JSON.stringify({username: 'customer', password: 'COMP5348'})
})
.then(r => r.json())
.then(user => {
  console.log('Logged in:', user);
  localStorage.setItem('user', JSON.stringify(user));
  
  // 2. 创建订单
  return fetch('http://localhost:8080/api/orders', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Idempotency-Key': 'test-' + Date.now(),
      'X-User-Id': user.userId.toString()
    },
    body: JSON.stringify({
      productId: 1,
      quantity: 1
    })
  });
})
.then(r => {
  console.log('Response status:', r.status);
  return r.json();
})
.then(order => {
  console.log('Order created:', order);
  
  // 3. 获取订单列表
  const user = JSON.parse(localStorage.getItem('user'));
  return fetch(`http://localhost:8080/api/orders?userId=${user.userId}`);
})
.then(r => r.json())
.then(orders => {
  console.log('All orders:', orders);
});
```

### 使用curl

```bash
# 1. 登录获取用户信息
curl -X POST http://localhost:8080/api/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"customer\",\"password\":\"COMP5348\"}"

# 记录返回的userId（假设是1）

# 2. 创建订单
curl -X POST http://localhost:8080/api/orders ^
  -H "Content-Type: application/json" ^
  -H "Idempotency-Key: test-12345" ^
  -H "X-User-Id: 1" ^
  -d "{\"productId\":1,\"quantity\":1}"

# 3. 查看订单
curl "http://localhost:8080/api/orders?userId=1"
```

## 📊 完整的服务检查清单

在创建订单之前，确保：

- [ ] **Store Service** 运行在 http://localhost:8080
  ```bash
  curl http://localhost:8080/api/products
  ```

- [ ] **Bank Service** 运行在 http://localhost:8081
  ```bash
  curl http://localhost:8081/api/payments
  ```

- [ ] **Delivery Service** 运行在 http://localhost:8082
  ```bash
  curl http://localhost:8082/api/shipments
  ```

- [ ] **Email Service** 运行在 http://localhost:8083
  ```bash
  curl http://localhost:8083/api/emails
  ```

- [ ] **数据库** 有库存
  ```sql
  SELECT * FROM store.warehouse_stock WHERE product_id = 1;
  ```

- [ ] **用户已登录**
  ```javascript
  console.log(localStorage.getItem('user'));
  ```

## 🎯 快速修复脚本

如果订单功能完全不工作，尝试重置：

```sql
-- 连接数据库
psql -U postgres -d DumbDumbSkateshop

-- 清空订单（保留用户和产品）
TRUNCATE TABLE store.order_item CASCADE;
TRUNCATE TABLE store.orders CASCADE;

-- 补充库存
UPDATE store.warehouse_stock SET quantity = 100;

-- 查看结果
SELECT * FROM store.warehouse_stock;
```

然后重启所有服务，重新登录并测试。

## 📝 预期行为

### 成功创建订单后：

1. **前端显示**：绿色提示 "Order #X placed successfully!"
2. **My Orders 标签**：显示新订单，状态为 "PAID" 或 "CREATED"
3. **后端日志**：完整的订单创建流程日志
4. **数据库**：orders表中有新记录

### 订单状态流转：

```
CREATED → PAID → (等待Delivery回调) → FULFILLED → DELIVERED
```

或失败情况：
```
CREATED → FAILED (支付失败)
CREATED → PAID → CANCELLED (用户取消)
```

## 🆘 还是不行？

提供以下信息：
1. **浏览器控制台完整日志** (Console标签)
2. **Network标签** 中 `/api/orders` 请求的详情
3. **后端日志** 从点击按钮开始的完整输出
4. **数据库查询结果**：
   ```sql
   SELECT * FROM store.orders ORDER BY id DESC LIMIT 1;
   SELECT * FROM store.warehouse_stock WHERE product_id = 1;
   ```

这样我才能准确定位问题！💪


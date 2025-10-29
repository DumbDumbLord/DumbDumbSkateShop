# 🚀 完整安装和启动指南

## ✅ 完成的功能

### 1. 多仓库订单分配
- 智能库存分配算法
- 优先单仓库，不足时多仓库组合
- 自动为每个仓库创建配送请求

### 2. RabbitMQ消息队列
- 订单异步处理
- 邮件异步发送
- 失败重试机制

### 3. 完整邮件通知
- PICKED_UP（已取件）
- IN_TRANSIT（运输中）
- OUT_FOR_DELIVERY（即将送达）
- DELIVERED（已送达）
- LOST（丢失）

---

## 📋 安装步骤

### 步骤1: 安装RabbitMQ

#### Windows (Docker方式 - 推荐):
```powershell
# 1. 确保已安装Docker Desktop
# 下载: https://www.docker.com/products/docker-desktop

# 2. 启动RabbitMQ容器
docker run -d --name rabbitmq `
  -p 5672:5672 `
  -p 15672:15672 `
  rabbitmq:3-management

# 3. 验证运行
docker ps

# 4. 访问管理界面
# 浏览器打开: http://localhost:15672
# 登录: guest / guest
```

### 步骤2: 刷新Gradle依赖

**重要！必须执行这步，否则会有编译错误**

#### IntelliJ IDEA:
```
1. 右键点击 store/build.gradle.kts
2. 选择 "Reload Gradle Project"
3. 或点击右上角的 Gradle 刷新图标 🔄
```

#### VS Code / Cursor:
```powershell
# 在项目根目录执行
.\gradlew :store:build
```

#### Command Line:
```powershell
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :store:build
```

### 步骤3: 启动后端服务

#### 启动所有服务（4个终端窗口）:

**终端1 - Store Service (主服务)**:
```powershell
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :store:bootRun
```

**终端2 - Bank Service**:
```powershell
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :bank:bootRun
```

**终端3 - Delivery Service**:
```powershell
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :delivery:bootRun
```

**终端4 - Email Service**:
```powershell
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :email:bootRun
```

### 步骤4: 验证服务运行

```powershell
# 测试Store Service
curl http://localhost:8080/api/products

# 测试Bank Service  
curl http://localhost:8081/api/payments

# 测试Delivery Service
curl http://localhost:8082/api/shipments

# 测试Email Service
curl http://localhost:8083/api/emails

# 测试RabbitMQ
curl http://localhost:15672
```

### 步骤5: 启动前端

```powershell
cd frontend
npm install   # 首次运行需要
npm start
```

---

## 🧪 测试功能

### 测试1: 单仓库订单

```powershell
# 1. 确保有足够库存
# 打开浏览器 http://localhost:3000
# 登录: customer / COMP5348

# 2. 选择一个产品，数量设为5
# 3. 点击 "Place Order"

# 4. 查看后端日志，应该看到:
# ✓ Single warehouse can fulfill: Sydney Warehouse
```

### 测试2: 多仓库订单

```sql
-- 1. 设置测试数据（在数据库中执行）
UPDATE store.warehouse_stock 
SET quantity = 30 
WHERE warehouse_id = 1 AND product_id = 1;

UPDATE store.warehouse_stock 
SET quantity = 30 
WHERE warehouse_id = 2 AND product_id = 1;
```

```bash
# 2. 下单50个（超过单个仓库库存）
curl -X POST http://localhost:8080/api/async/orders \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: test-multi-$(date +%s)" \
  -H "X-User-Id: 1" \
  -d '{"productId": 1, "quantity": 50}'
```

**预期结果**:
```
=== Smart Stock Allocation ===
× Single warehouse insufficient, trying multiple warehouses
✓ Allocated 30 units from warehouse: Sydney Warehouse
✓ Allocated 20 units from warehouse: Melbourne Warehouse
=== Multi-warehouse allocation completed: 2 warehouses used ===
```

### 测试3: 异步订单API

```bash
# 使用异步API
curl -X POST http://localhost:8080/api/async/orders \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: async-test-$(date +%s)" \
  -H "X-User-Id: 1" \
  -d '{"productId": 1, "quantity": 2}'
```

**预期响应** (202 Accepted - 立即返回):
```json
{
  "message": "Order received and is being processed",
  "idempotencyKey": "async-test-1234567890",
  "status": "PROCESSING"
}
```

**后台处理** (查看Store服务日志):
```
=== Processing Order from Queue ===
UserId: 1, ProductId: 1, Quantity: 2
...
=== Order Processing Completed ===
```

### 测试4: RabbitMQ队列监控

```
1. 打开浏览器: http://localhost:15672
2. 登录: guest / guest
3. 点击 "Queues" 标签
4. 应该看到:
   - order.processing.queue
   - email.notification.queue
   - order.processing.dlq

5. 发送几个订单
6. 观察队列中的消息数量变化
```

### 测试5: 配送状态邮件通知

```bash
# 模拟不同的配送状态
# PICKED_UP
curl -X POST http://localhost:8080/api/webhooks/delivery \
  -H "Content-Type: application/json" \
  -d '{
    "shipmentId": 1,
    "orderId": 1,
    "newStatus": "PICKED_UP",
    "eventTime": "2025-10-29T10:00:00Z"
  }'

# IN_TRANSIT
curl -X POST http://localhost:8080/api/webhooks/delivery \
  -H "Content-Type: application/json" \
  -d '{
    "shipmentId": 1,
    "orderId": 1,
    "newStatus": "IN_TRANSIT",
    "eventTime": "2025-10-29T11:00:00Z"
  }'

# OUT_FOR_DELIVERY
curl -X POST http://localhost:8080/api/webhooks/delivery \
  -H "Content-Type: application/json" \
  -d '{
    "shipmentId": 1,
    "orderId": 1,
    "newStatus": "OUT_FOR_DELIVERY",
    "eventTime": "2025-10-29T12:00:00Z"
  }'

# DELIVERED
curl -X POST http://localhost:8080/api/webhooks/delivery \
  -H "Content-Type: application/json" \
  -d '{
    "shipmentId": 1,
    "orderId": 1,
    "newStatus": "DELIVERED",
    "eventTime": "2025-10-29T13:00:00Z"
  }'
```

---

## 🔧 常见问题

### Q1: Linter错误 "cannot be resolved"

**原因**: Gradle还没下载RabbitMQ依赖

**解决**:
```
IntelliJ: 右键 build.gradle.kts → Reload Gradle Project
或执行: .\gradlew :store:build
```

### Q2: RabbitMQ连接失败

**错误**: `Connection refused`

**解决**:
```powershell
# 检查Docker容器
docker ps

# 如果没运行，启动它
docker start rabbitmq

# 或重新创建
docker rm rabbitmq
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```

### Q3: 订单没有被处理

**检查**:
1. RabbitMQ是否运行
2. 后端日志中查找"Processing Order from Queue"
3. RabbitMQ管理界面 → Queues → 检查Consumer数量

### Q4: 多仓库分配不生效

**原因**: 可能所有商品都在一个仓库有足够库存

**测试方法**:
```sql
-- 减少每个仓库的库存
UPDATE store.warehouse_stock 
SET quantity = 30 
WHERE product_id = 1;

-- 然后下单超过30个
```

---

## 📊 API对比

### 同步API vs 异步API

| 特性 | 同步API `/api/orders` | 异步API `/api/async/orders` |
|------|----------------------|---------------------------|
| 响应时间 | 慢（等待Bank/Delivery） | 快（立即返回202） |
| 可靠性 | Bank宕机→订单失败 | Bank宕机→订单排队 |
| 状态返回 | 立即返回最终状态 | 返回PROCESSING状态 |
| 适用场景 | 演示完整流程 | 生产环境 |

---

## 📁 项目文件结构

```
Tutorial-07-Group-04/
├── store/
│   ├── src/main/java/com/comp5348/store/
│   │   ├── config/
│   │   │   ├── RabbitMQConfig.java          ✨ 新增
│   │   │   ├── RestClientConfig.java
│   │   │   └── SecurityConfig.java
│   │   ├── controller/
│   │   │   ├── AsyncOrderController.java    ✨ 新增
│   │   │   ├── AuthController.java
│   │   │   ├── OrderController.java
│   │   │   ├── ProductController.java
│   │   │   ├── WarehouseController.java
│   │   │   └── WebhookController.java
│   │   ├── dto/
│   │   │   ├── EmailMessage.java            ✨ 新增
│   │   │   ├── OrderMessage.java            ✨ 新增
│   │   │   ├── WarehouseAllocation.java     ✨ 新增
│   │   │   └── ...
│   │   ├── service/
│   │   │   ├── EmailMessageConsumer.java    ✨ 新增
│   │   │   ├── OrderMessageConsumer.java    ✨ 新增
│   │   │   ├── RabbitMQProducer.java        ✨ 新增
│   │   │   ├── InventoryService.java        🔄 修改
│   │   │   ├── DeliveryWebhookService.java  🔄 修改
│   │   │   └── ...
│   │   └── ...
│   ├── build.gradle.kts                     🔄 修改
│   └── src/main/resources/application.yml   🔄 修改
├── frontend/                                ✨ 完整新增
├── RABBITMQ_SETUP.md                        ✨ 新增
└── COMPLETE_SETUP_GUIDE.md                  ✨ 新增
```

---

## 🎓 课程要求对照表

| 需求 | 实现 | 文件位置 |
|------|------|---------|
| 多仓库订单分配 | ✅ | `InventoryService.reserveStock()` |
| 异步消息处理 | ✅ | `OrderMessageConsumer.java` |
| Message-oriented middleware | ✅ | RabbitMQ |
| 事务支持 | ✅ | `@Transactional` + 补偿机制 |
| 高可用性 | ✅ | 消息队列 + 重试 + DLQ |
| 容错性 | ✅ | 异步处理 + 失败重试 |
| 完整邮件通知 | ✅ | `DeliveryWebhookService` |
| 前端界面 | ✅ | React 前端（用户+管理员） |

---

## 🎉 演示建议

### 演示场景1: 单仓库订单
1. 登录系统
2. 下单10个商品
3. 展示后端日志：单仓库满足
4. 展示订单状态更新

### 演示场景2: 多仓库订单
1. 设置库存（每个仓库30个）
2. 下单50个
3. 展示后端日志：多仓库组合
4. 展示为每个仓库创建配送请求

### 演示场景3: 异步处理
1. 使用异步API下单
2. 展示立即返回202
3. 展示RabbitMQ队列监控
4. 展示后台异步处理日志

### 演示场景4: 配送状态通知
1. 模拟配送状态更新
2. 展示每个状态的邮件通知
3. 展示完整的订单生命周期

---

## 📞 需要帮助？

如果遇到问题：
1. 检查所有服务是否运行（Store, Bank, Delivery, Email, RabbitMQ）
2. 查看后端日志的完整错误信息
3. 检查RabbitMQ管理界面的队列状态
4. 验证数据库连接

祝演示成功！🎓🎉


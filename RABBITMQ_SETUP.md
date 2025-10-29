# 🐰 RabbitMQ 安装和使用指南

## 📋 已实现的功能

### ✅ 多仓库订单分配
- 优先使用单仓库
- 单仓库不足时，自动从多个仓库分配
- 支持为每个仓库创建独立配送请求

### ✅ RabbitMQ消息队列
- **订单队列** (`order.processing.queue`): 异步处理订单创建
- **邮件队列** (`email.notification.queue`): 异步发送邮件通知
- **死信队列** (`order.processing.dlq`): 处理失败的订单

### ✅ 完整的配送状态邮件通知
- ✅ PICKUP/PICKED_UP - 货物已取件
- ✅ IN_TRANSIT/ON_THE_WAY - 运输中
- ✅ OUT_FOR_DELIVERY - 即将送达
- ✅ DELIVERED - 已送达
- ✅ LOST - 丢失

---

## 🚀 快速开始

### 步骤1: 安装RabbitMQ

#### Windows 安装方法：

**方法A: 使用Docker（推荐）**
```powershell
# 1. 安装Docker Desktop (如果还没装)
# 下载: https://www.docker.com/products/docker-desktop

# 2. 启动RabbitMQ容器
docker run -d --name rabbitmq `
  -p 5672:5672 `
  -p 15672:15672 `
  rabbitmq:3-management

# 3. 等待启动完成（约30秒）
# 访问管理界面: http://localhost:15672
# 默认用户名/密码: guest/guest
```

**方法B: 直接安装**
```powershell
# 1. 下载并安装Erlang
# https://www.erlang.org/downloads

# 2. 下载并安装RabbitMQ
# https://www.rabbitmq.com/download.html

# 3. 启动服务
rabbitmq-server start

# 4. 启用管理插件
rabbitmq-plugins enable rabbitmq_management
```

### 步骤2: 验证RabbitMQ运行

```powershell
# 检查RabbitMQ是否运行
curl http://localhost:15672

# 应该能看到RabbitMQ管理界面
```

---

## 🏗️ 项目架构

### 消息流程图

```
用户请求下单
    ↓
异步API: POST /api/async/orders
    ↓
发送消息到 [订单队列]
    ↓ (立即返回202 Accepted)
返回: "Order is being processed"

后台异步处理:
[订单队列] → OrderMessageConsumer
    ↓
1. 检查库存（多仓库支持）
2. 创建订单
3. 调用Bank支付
4. 创建配送请求（每个仓库）
5. 发送邮件消息到 [邮件队列]
    ↓
[邮件队列] → EmailMessageConsumer
    ↓
发送邮件通知
```

### 配送状态更新流程

```
DeliveryCo更新状态
    ↓
Webhook: POST /api/webhooks/delivery
    ↓
DeliveryWebhookService
    ↓
根据状态发送邮件:
- PICKUP → "货物已取件"
- IN_TRANSIT → "运输中"
- OUT_FOR_DELIVERY → "即将送达"
- DELIVERED → "已送达"
```

---

## 🎯 API使用指南

### 1. 同步订单API（原有方式）

```bash
POST /api/orders
Headers:
  Idempotency-Key: order-12345
  X-User-Id: 1
  Content-Type: application/json
Body:
{
  "productId": 1,
  "quantity": 10
}

Response: 200 OK
{
  "orderId": 1,
  "status": "PAID",
  "totalAmount": 199.99
}
```

### 2. 异步订单API（新增 - 使用消息队列）

```bash
POST /api/async/orders
Headers:
  Idempotency-Key: order-12345
  X-User-Id: 1
  Content-Type: application/json
Body:
{
  "productId": 1,
  "quantity": 10
}

Response: 202 Accepted (立即返回)
{
  "message": "Order received and is being processed",
  "idempotencyKey": "order-12345",
  "status": "PROCESSING"
}
```

**优点**：
- ✅ 响应速度快（不等待Bank/Delivery调用）
- ✅ 高可用性（即使Bank服务暂时不可用，订单也不会丢失）
- ✅ 解耦（订单处理与请求处理分离）

---

## 📊 多仓库订单分配示例

### 场景1: 单仓库够用

```
订单: 产品A × 50
仓库1: 100个 ✓
仓库2: 30个

结果: 从仓库1发货 50个
```

**后端日志**：
```
=== Smart Stock Allocation ===
Product: 1, Required: 50
✓ Single warehouse can fulfill: Sydney Warehouse
Reserved 50 units from warehouse: Sydney Warehouse
```

### 场景2: 需要多仓库组合

```
订单: 产品A × 100
仓库1: 60个
仓库2: 50个

结果: 
- 从仓库1发货 60个
- 从仓库2发货 40个
```

**后端日志**：
```
=== Smart Stock Allocation ===
Product: 1, Required: 100
× Single warehouse insufficient, trying multiple warehouses
✓ Allocated 60 units from warehouse: Sydney Warehouse
✓ Allocated 40 units from warehouse: Melbourne Warehouse
=== Multi-warehouse allocation completed: 2 warehouses used ===
```

---

## 🧪 测试步骤

### 测试1: 测试多仓库分配

```sql
-- 1. 设置测试库存
UPDATE store.warehouse_stock 
SET quantity = 30 
WHERE warehouse_id = 1 AND product_id = 1;

UPDATE store.warehouse_stock 
SET quantity = 30 
WHERE warehouse_id = 2 AND product_id = 1;

-- 2. 下单50个（需要两个仓库）
```

```bash
curl -X POST http://localhost:8080/api/async/orders \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: test-multi-warehouse" \
  -H "X-User-Id: 1" \
  -d '{"productId": 1, "quantity": 50}'
```

**查看日志**应该能看到多仓库分配。

### 测试2: 测试RabbitMQ队列

```bash
# 1. 访问RabbitMQ管理界面
浏览器打开: http://localhost:15672
登录: guest / guest

# 2. 查看Queues标签
应该能看到:
- order.processing.queue
- email.notification.queue
- order.processing.dlq

# 3. 发送异步订单
curl -X POST http://localhost:8080/api/async/orders ...

# 4. 在RabbitMQ界面观察:
- 消息数量变化
- Consumer连接状态
- 消息处理速率
```

### 测试3: 测试配送状态邮件

```bash
# 模拟配送状态更新
curl -X POST http://localhost:8080/api/webhooks/delivery \
  -H "Content-Type: application/json" \
  -d '{
    "shipmentId": 1,
    "orderId": 1,
    "newStatus": "PICKED_UP",
    "eventTime": "2025-10-29T10:00:00Z"
  }'

# 后端日志应该显示邮件发送
```

---

## 🔧 配置文件说明

### application.yml

```yaml
spring:
  rabbitmq:
    host: localhost      # RabbitMQ地址
    port: 5672          # AMQP端口
    username: guest     # 用户名
    password: guest     # 密码
    listener:
      simple:
        acknowledge-mode: auto  # 自动确认消息
        retry:
          enabled: true        # 启用重试
          initial-interval: 3000  # 首次重试间隔
          max-attempts: 3      # 最大重试次数
```

---

## 🎓 课程要求对照

| 需求 | 实现方式 | 完成度 |
|------|---------|--------|
| 多仓库订单分配 | `InventoryService.reserveStock()` | ✅ 100% |
| 异步消息处理 | RabbitMQ + Consumer | ✅ 100% |
| Message-Oriented Middleware | RabbitMQ | ✅ 100% |
| 事务支持 | `@Transactional` + 补偿机制 | ✅ 100% |
| 配送状态通知 | Webhook + 邮件队列 | ✅ 100% |
| 高可用性 | 消息队列 + 重试机制 + DLQ | ✅ 100% |
| 容错性 | 异步处理 + 失败重试 | ✅ 100% |

---

## 📝 项目文件清单

### 新增文件
```
store/
├── config/
│   └── RabbitMQConfig.java           # RabbitMQ配置
├── dto/
│   ├── OrderMessage.java             # 订单消息
│   ├── EmailMessage.java             # 邮件消息
│   └── WarehouseAllocation.java      # 仓库分配信息
├── service/
│   ├── RabbitMQProducer.java         # 消息生产者
│   ├── OrderMessageConsumer.java     # 订单消息消费者
│   └── EmailMessageConsumer.java     # 邮件消息消费者
└── controller/
    └── AsyncOrderController.java     # 异步订单API
```

### 修改文件
```
store/
├── build.gradle.kts                  # 添加RabbitMQ依赖
├── resources/application.yml          # RabbitMQ配置
├── service/
│   ├── InventoryService.java         # 多仓库分配逻辑
│   └── DeliveryWebhookService.java   # 完整邮件通知
```

---

## 🚨 常见问题

### Q1: RabbitMQ连接失败

**错误**: `Connection refused: connect`

**解决**:
```powershell
# 检查RabbitMQ是否运行
docker ps | findstr rabbitmq

# 如果没有运行，启动它
docker start rabbitmq

# 或重新创建容器
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```

### Q2: 消息没有被消费

**检查**:
1. RabbitMQ管理界面 → Queues → 查看Consumer数量
2. 后端日志 → 查找"Processing Order from Queue"
3. 确认`@RabbitListener`注解的类被Spring扫描到

### Q3: 订单处理失败

**检查DLQ**:
```
RabbitMQ管理界面 → Queues → order.processing.dlq
查看失败的消息内容和错误原因
```

---

## 🎉 总结

现在你的系统支持：

1. ✅ **多仓库智能分配** - 自动选择最优仓库组合
2. ✅ **异步订单处理** - 提高响应速度和可靠性
3. ✅ **消息队列** - RabbitMQ实现解耦和异步
4. ✅ **完整邮件通知** - 所有配送状态都有通知
5. ✅ **高可用性** - 失败重试 + 死信队列
6. ✅ **事务一致性** - 补偿机制保证数据一致

完全满足课程对"message-oriented middleware"和"availability and robustness"的要求！🎓



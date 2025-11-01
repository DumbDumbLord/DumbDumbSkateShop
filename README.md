# 在线商店系统 (Online Store Application)

基于 Spring Boot + React + RabbitMQ 的分布式电商系统，支持多仓库智能分配和异步消息处理。

---

## 📋 项目简介

本项目实现了一个功能完整的在线商店系统，集成了以下外部服务：
- **Bank Service** - 支付和退款处理
- **DeliveryCo Service** - 物流配送管理
- **EmailService** - 邮件通知服务
- **RabbitMQ** - 消息队列中间件

### 核心特性
✅ 多仓库智能分配（单仓优先 → 多仓组合）  
✅ 异步消息处理（RabbitMQ）  
✅ 订单取消 + 自动退款  
✅ 完整的配送状态通知  
✅ 幂等性保证  
✅ 失败补偿机制  

---

## 🛠️ 技术栈

### 后端
- **框架**: Spring Boot 3.x
- **数据库**: PostgreSQL 16
- **消息队列**: RabbitMQ 3.x
- **ORM**: Spring Data JPA (Hibernate)
- **安全**: Spring Security + JWT
- **构建工具**: Gradle 8.x

### 前端
- **框架**: React 18
- **HTTP 客户端**: Axios
- **样式**: CSS

### 部署
- **容器化**: Docker (RabbitMQ)
- **数据库管理**: pgAdmin / DBeaver

---

## 🚀 快速启动

### 前置要求
- JDK 17 或更高版本
- Node.js 16+ & npm
- PostgreSQL 16+
- Docker (用于 RabbitMQ)

### 1. 启动 RabbitMQ

```bash
docker run -d --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  rabbitmq:3-management
```

访问管理界面：http://localhost:15672 (guest/guest)

### 2. 配置数据库

创建 4 个数据库：
```sql
CREATE DATABASE store_db;
CREATE DATABASE bank_db;
CREATE DATABASE delivery_db;
CREATE DATABASE email_db;
```

### 3. 启动后端服务

**方式 1：使用 Gradle（推荐）**

在 4 个独立终端中运行：
```bash
# 终端 1 - Store
.\gradlew :store:bootRun

# 终端 2 - Bank
.\gradlew :bank:bootRun

# 终端 3 - Delivery
.\gradlew :delivery:bootRun

# 终端 4 - Email
.\gradlew :email:bootRun
```

**方式 2：打包后运行**
```bash
.\gradlew build
java -jar store/build/libs/store.jar
java -jar bank/build/libs/bank.jar
java -jar delivery/build/libs/delivery.jar
java -jar email/build/libs/email.jar
```

### 4. 启动前端

```bash
cd frontend
npm install
npm start
```

访问：http://localhost:3000

---

## 👤 预设账户

### 用户账户（作业要求）
- **用户名**: `customer`
- **密码**: `COMP5348`

### 管理员账户
- **用户名**: `admin`
- **密码**: `admin123`

---

## 📡 服务端口

| 服务 | 端口 | 说明 |
|------|------|------|
| Store | 8080 | 商店主服务 |
| Bank | 8081 | 银行服务 |
| Delivery | 8082 | 配送服务 |
| Email | 8083 | 邮件服务 |
| Frontend | 3000 | React 前端 |
| RabbitMQ | 5672 | AMQP 端口 |
| RabbitMQ UI | 15672 | 管理界面 |

---

## 📂 项目结构

```
Tutorial-07-Group-04/
├── store/              # 商店服务（主服务）
│   ├── src/main/java/
│   │   └── com/comp5348/store/
│   │       ├── controller/    # REST API
│   │       ├── service/       # 业务逻辑
│   │       ├── repository/    # 数据访问
│   │       ├── model/         # 实体类
│   │       ├── dto/           # 数据传输对象
│   │       ├── config/        # 配置类
│   │       └── exception/     # 异常处理
│   └── src/main/resources/
│       └── application.yml    # 配置文件
├── bank/               # 银行服务
├── delivery/           # 配送服务
├── email/              # 邮件服务
├── frontend/           # React 前端
│   ├── src/
│   │   ├── pages/     # 页面组件
│   │   ├── services/  # API 调用
│   │   └── context/   # 状态管理
│   └── package.json
├── build.gradle.kts    # Gradle 配置
├── settings.gradle.kts
└── README.md
```

---

## 🔌 核心 API 端点

### 用户认证
```
POST /api/auth/register    # 用户注册
POST /api/auth/login       # 用户登录
```

### 订单管理
```
POST   /api/orders              # 创建订单
GET    /api/orders              # 查询订单（支持 userId 过滤）
GET    /api/orders/{id}         # 获取订单详情
DELETE /api/orders/{id}/cancel  # 取消订单
```

### 产品管理
```
GET  /api/products     # 获取所有产品
POST /api/products     # 创建产品（管理员）
```

### 仓库管理
```
GET  /api/warehouses        # 获取所有仓库
POST /api/warehouses        # 创建仓库（管理员）
GET  /api/warehouses/stock  # 查看库存
```

### Webhook
```
POST /api/webhooks/delivery  # DeliveryCo 回调
```

---

## 🧪 测试场景

### 场景 1：单仓库订单
1. 登录 `customer` / `COMP5348`
2. 选择产品，数量 ≤ 单个仓库库存
3. 下单
4. 观察日志：✅ Single warehouse allocation

### 场景 2：多仓库订单
**准备数据：**
```sql
UPDATE warehouse_stock SET qty = 3 WHERE warehouse_id = 1 AND product_id = 1;
UPDATE warehouse_stock SET qty = 5 WHERE warehouse_id = 2 AND product_id = 1;
```

**测试：**
1. 订购 10 件 Product 1
2. 观察日志：✅ Multiple warehouse allocation: 2 warehouses used

### 场景 3：订单取消 + 退款
1. 创建订单（支付成功）
2. 点击 "Cancel"
3. 观察：
   - Store 日志：库存回滚
   - Bank 日志：退款成功
   - Email 日志：发送 CANCELLED + REFUNDED 邮件

### 场景 4：配送状态通知
创建订单后，每 5 秒观察 Email 日志：
- PICKUP 邮件
- IN_TRANSIT 邮件
- OUT_FOR_DELIVERY 邮件
- DELIVERED 邮件

---

## 📊 数据库初始化

系统使用 `DataInitializer.java` 自动初始化以下数据：

### 用户
- customer / COMP5348
- admin / admin123

### 仓库
- Warehouse A (Sydney)
- Warehouse B (Melbourne)
- Warehouse C (Brisbane)

### 产品
- Laptop ($1200)
- Smartphone ($800)
- Headphones ($150)

### 库存
每个仓库每个产品初始库存：50

---

## 🔍 监控和调试

### RabbitMQ 管理界面
- URL: http://localhost:15672
- 用户名/密码: guest/guest
- 功能：查看队列、消息、消费者状态

### 日志查看
所有服务输出详细日志，包括：
- 订单创建流程
- 多仓库分配决策
- 支付/退款状态
- 配送状态变化
- 邮件发送记录

### 关键日志示例
```
✅ Multiple warehouse allocation successful: 2 warehouses used
OrderItem created: 7 units from warehouse Warehouse C
OrderItem created: 3 units from warehouse Warehouse B
Published refund request for orderId: 2
Processing email notification for orderId: 1, type: DELIVERED
```

---

## 🛡️ 失败场景处理

### 1. 支付失败
- 自动回滚库存
- 订单状态 → FAILED
- 发送失败通知邮件

### 2. 库存不足
- 抛出 `InsufficientStockException`
- 前端显示错误信息
- 不创建订单

### 3. 包裹丢失
- DeliveryCo 回调 LOST 状态
- 订单状态 → LOST
- 发送丢失通知邮件

### 4. 退款失败
- Bank 捕获异常
- 发送 REFUND_FAILED 邮件
- 建议联系客服

---

## 📚 相关文档

- `MULTI_WAREHOUSE_TEST_GUIDE.md` - 多仓库测试详细指南
- `EMAIL_NOTIFICATION_STATUS.md` - 邮件通知实现状态
- `IMPLEMENTATION_COMPLETE.md` - 完整实现报告
- `REMAINING_TASKS.md` - 剩余任务清单

---

## 👥 团队成员

Tutorial-07-Group-04

（在提交时填写实际团队成员信息）

---

## 📝 注意事项

1. **首次启动**：确保 PostgreSQL 和 RabbitMQ 都已启动
2. **数据重置**：使用 `DataInitializer` 或手动清空数据库
3. **端口冲突**：确保所需端口未被占用
4. **前端代理**：前端自动代理 `/api` 到 `localhost:8080`

---

## 🎯 核心功能完成度

| 功能模块 | 状态 |
|---------|------|
| 用户认证 | ✅ 100% |
| 多仓库分配 | ✅ 100% |
| Bank 集成 | ✅ 100% |
| Delivery 集成 | ✅ 100% |
| Email 集成 | ✅ 100% |
| RabbitMQ 消息队列 | ✅ 100% |
| 订单取消/退款 | ✅ 100% |
| 前端界面 | ✅ 100% |

---

## 📞 支持

遇到问题？请参考：
1. 检查日志输出
2. 查看 `REMAINING_TASKS.md`
3. 联系团队成员

---

## 📄 License

本项目仅用于 COMP5348 课程作业，不得用于商业用途。

---

**最后更新**: 2025-10-30








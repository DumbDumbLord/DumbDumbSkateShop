# Bank System Improvement Guide

## 🎯 改进概览

本次改进将 Bank 服务从一个简单的支付模拟器升级为一个**真实的银行账户系统**，实现了：

### ✅ 完成的改进

1. **真实的账户系统** - 有账户号、余额、账户类型
2. **余额管理** - 真实的扣款和转账
3. **完整的交易记录** - 记录转出/转入账户
4. **初始数据** - 默认账户和初始余额
5. **更多交易类型** - PAYMENT, REFUND, TRANSFER, DEPOSIT, WITHDRAWAL
6. **查询功能** - 可以查余额、查交易历史
7. **用户注册自动创建银行账户** - 每个新用户注册时自动获得 $10,000 初始余额

---

## 📁 新增和修改的文件

### Bank 服务

#### 新增文件：
1. `bank/src/main/java/com/comp5348/bank/domain/AccountType.java` - 账户类型枚举
2. `bank/src/main/java/com/comp5348/bank/domain/AccountStatus.java` - 账户状态枚举
3. `bank/src/main/java/com/comp5348/bank/domain/BankAccount.java` - 银行账户实体
4. `bank/src/main/java/com/comp5348/bank/repo/BankAccountRepository.java` - 账户 Repository
5. `bank/src/main/java/com/comp5348/bank/service/AccountService.java` - 账户服务
6. `bank/src/main/java/com/comp5348/bank/util/DataInitializer.java` - 数据初始化
7. `bank/src/main/java/com/comp5348/bank/api/AccountController.java` - 账户管理 API

#### 修改文件：
1. `bank/src/main/java/com/comp5348/bank/domain/TxType.java` - 添加更多交易类型
2. `bank/src/main/java/com/comp5348/bank/domain/PaymentTxn.java` - 添加账户关联字段
3. `bank/src/main/java/com/comp5348/bank/service/BankService.java` - 改进支付/退款逻辑
4. `bank/src/main/java/com/comp5348/bank/api/PaymentController.java` - 更新 API 以支持 userId
5. `bank/src/main/java/com/comp5348/bank/service/RefundConsumer.java` - 更新退款处理

### Store 服务

#### 修改文件：
1. `store/src/main/java/com/comp5348/store/service/BankClient.java` - 添加账户创建和查询方法
2. `store/src/main/java/com/comp5348/store/service/AuthService.java` - 用户注册时创建银行账户
3. `store/src/main/java/com/comp5348/store/service/OrderService.java` - 支付时传入 userId

---

## 🏦 核心实体

### BankAccount (银行账户)

```java
- id: Long                    // 账户ID
- accountNumber: String       // 账户号（BANK-XXXXXXXXXX）
- holderName: String          // 账户持有人姓名
- balance: BigDecimal         // 账户余额
- accountType: AccountType    // 账户类型（PERSONAL/MERCHANT）
- status: AccountStatus       // 账户状态（ACTIVE/FROZEN/CLOSED）
- userId: Long                // 关联的用户ID
- createdAt: Instant          // 创建时间
- updatedAt: Instant          // 更新时间
```

### PaymentTxn (交易记录) - 增强版

```java
// 原有字段
- id: Long
- type: TxType                // PAYMENT/REFUND/TRANSFER/DEPOSIT/WITHDRAWAL
- status: TxStatus            // SUCCESS/FAILED/REFUNDED
- orderId: Long
- amount: BigDecimal
- idempotencyKey: String
- bankTxId: String
- createdAt: Instant

// 新增字段
- fromAccountId: Long         // 转出账户ID
- toAccountId: Long           // 转入账户ID
- balanceAfter: BigDecimal    // 交易后余额
- description: String         // 交易描述
```

---

## 🔄 工作流程

### 1. 用户注册流程

```
用户注册 (Store Service)
    ↓
创建 User 实体
    ↓
调用 Bank API 创建账户
    ↓
Bank Service 创建账户
    - 生成账户号
    - 设置初始余额 $10,000
    - 记录初始存款交易
    ↓
返回成功
```

### 2. 支付流程

```
用户下单 (Store Service)
    ↓
预留库存
    ↓
调用 Bank API 支付 (传入 userId, orderId, amount)
    ↓
Bank Service 处理支付
    - 查找用户账户
    - 查找商店收款账户
    - 检查余额是否充足
    - 如果充足：扣款 → 转账 → 记录交易
    - 如果不足：返回失败
    ↓
返回支付结果
    ↓
如果成功：订单状态 → PAID
如果失败：回滚库存，订单状态 → FAILED
```

### 3. 退款流程

```
用户取消订单 (Store Service)
    ↓
发布退款请求 (MQ)
    ↓
Bank Service 处理退款 (RefundConsumer)
    - 查找商店账户
    - 查找用户账户
    - 从商店账户转账到用户账户
    - 记录退款交易
    ↓
发送邮件通知
```

---

## 🚀 API 接口

### 支付 API

**POST** `/api/payments?mock={fail|timeout}`

Request:
```json
{
  "userId": 1,
  "orderId": 123,
  "idempotencyKey": "order-123",
  "amount": 199.99
}
```

Response:
```json
{
  "status": "SUCCESS",
  "bankTxId": "PAY-1234567890-123"
}
```

### 退款 API

**POST** `/api/refunds`

Request:
```json
{
  "userId": 1,
  "orderId": 123,
  "idempotencyKey": "order-123-refund",
  "amount": 199.99
}
```

Response:
```json
{
  "status": "REFUNDED",
  "bankTxId": "REF-1234567890-456"
}
```

### 账户管理 API

#### 创建账户
**POST** `/api/accounts`
```json
{
  "holderName": "John Doe",
  "accountType": "PERSONAL",
  "userId": 3,
  "initialBalance": 10000.00
}
```

#### 查询用户账户
**GET** `/api/accounts/user/{userId}`

#### 查询账户余额
**GET** `/api/accounts/{accountId}/balance`

#### 查询交易历史
**GET** `/api/accounts/{accountId}/transactions`

#### 存款（测试用）
**POST** `/api/accounts/{accountId}/deposit`
```json
{
  "amount": 1000.00,
  "description": "Test deposit"
}
```

#### 查询所有账户
**GET** `/api/accounts`

---

## 🧪 测试步骤

### 步骤 1: 启动所有服务

```bash
# Terminal 1 - Store Service
cd store
gradle bootRun

# Terminal 2 - Bank Service  
cd bank
gradle bootRun

# Terminal 3 - Delivery Service
cd delivery
gradle bootRun

# Terminal 4 - Email Service
cd email
gradle bootRun

# Terminal 5 - Frontend
cd frontend
npm start
```

### 步骤 2: 检查默认账户创建

启动 Bank 服务后，查看日志，应该看到：

```
=== Initializing Bank Data ===
✅ Created customer bank account: BANK-1234567890 with balance: 10000.00
✅ Created admin bank account: BANK-2345678901 with balance: 10000.00
✅ Created merchant account: BANK-3456789012 with balance: 0.00
Total accounts created: 3
```

### 步骤 3: 测试查询账户

使用 Postman 或 curl：

```bash
# 查询所有账户
curl http://localhost:8081/api/accounts

# 查询 customer 用户的账户 (userId=1)
curl http://localhost:8081/api/accounts/user/1

# 查询账户余额
curl http://localhost:8081/api/accounts/1/balance
```

### 步骤 4: 测试用户注册（自动创建银行账户）

1. 在前端注册一个新用户（或使用 API）
2. 查看 Store 和 Bank 服务日志
3. 应该看到：
   - Store 日志：`✅ Bank account created for user: newuser (ID: 3)`
   - Bank 日志：`Created bank account: BANK-XXXXXXXXXX for user: newuser with initial balance: 10000.00`

### 步骤 5: 测试支付流程

1. 登录 customer 账户
2. 下单购买商品
3. 查看日志，应该看到：
   - Store 日志：`Calling bank payment API for user 1 ...`
   - Bank 日志：`✅ PAYMENT SUCCESS: orderId=X amount=Y from account BANK-XXX to merchant account BANK-YYY`
4. 再次查询账户余额，应该看到余额减少

```bash
# 查询 customer 账户余额
curl http://localhost:8081/api/accounts/user/1
# balance 应该从 10000.00 减少

# 查询商店账户余额
curl http://localhost:8081/api/accounts/user/0
# balance 应该增加
```

### 步骤 6: 测试余额不足

1. 持续下单，直到余额不足
2. 应该看到支付失败
3. Bank 日志：`Insufficient balance for userId: 1, balance: X, required: Y`
4. 订单状态应该是 FAILED

### 步骤 7: 测试退款流程

1. 取消一个已支付的订单
2. 查看日志，应该看到：
   - Bank 日志：`✅ REFUND SUCCESS: orderId=X amount=Y from merchant account BANK-YYY to account BANK-XXX`
3. 查询账户余额，应该看到余额恢复

### 步骤 8: 测试交易历史

```bash
# 查询 customer 账户的交易历史
curl http://localhost:8081/api/accounts/1/transactions
```

应该看到所有支付和退款记录，包括：
- 初始存款 (DEPOSIT)
- 支付记录 (PAYMENT)
- 退款记录 (REFUND)

---

## 📊 数据库表结构

### bank_account 表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| account_number | VARCHAR(20) | 账户号（唯一） |
| holder_name | VARCHAR(100) | 账户持有人 |
| balance | DECIMAL(18,2) | 账户余额 |
| account_type | VARCHAR(16) | PERSONAL/MERCHANT |
| status | VARCHAR(16) | ACTIVE/FROZEN/CLOSED |
| user_id | BIGINT | 关联用户ID |
| created_at | TIMESTAMP | 创建时间 |
| updated_at | TIMESTAMP | 更新时间 |

### payment_txn 表（增强）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| type | VARCHAR(16) | 交易类型 |
| status | VARCHAR(16) | 交易状态 |
| order_id | BIGINT | 订单ID |
| amount | DECIMAL(18,2) | 金额 |
| idempotency_key | VARCHAR(64) | 幂等键（唯一） |
| bank_tx_id | VARCHAR(64) | 银行交易ID |
| from_account_id | BIGINT | 转出账户ID（新增） |
| to_account_id | BIGINT | 转入账户ID（新增） |
| balance_after | DECIMAL(18,2) | 交易后余额（新增） |
| description | VARCHAR(255) | 交易描述（新增） |
| created_at | TIMESTAMP | 创建时间 |

---

## 🎓 设计亮点

### 1. 真实性 (Real-world System)

- ✅ 模拟了真实银行系统的账户体系
- ✅ 实现了真实的余额检查和扣款
- ✅ 完整的交易记录，可追溯

### 2. 幂等性 (Idempotency)

- ✅ 通过 idempotencyKey 确保重复请求不会重复扣款
- ✅ 数据库层面的唯一约束

### 3. 可扩展性 (Extensibility)

- ✅ 支持多种交易类型（PAYMENT, REFUND, TRANSFER, DEPOSIT, WITHDRAWAL）
- ✅ 支持多种账户类型（PERSONAL, MERCHANT）
- ✅ 账户状态管理（ACTIVE, FROZEN, CLOSED）

### 4. 一致性 (Consistency)

- ✅ 使用事务确保转账的原子性
- ✅ 余额检查在事务内进行，避免并发问题

### 5. 用户体验 (User Experience)

- ✅ 新用户注册自动获得初始余额
- ✅ 余额不足时给出明确提示
- ✅ 完整的交易历史查询

---

## 🔍 常见问题

### Q: 如何给用户充值？

A: 使用存款 API：
```bash
curl -X POST http://localhost:8081/api/accounts/1/deposit \
  -H "Content-Type: application/json" \
  -d '{"amount": 5000.00, "description": "Recharge"}'
```

### Q: 如何查看所有交易记录？

A: 查询交易历史 API：
```bash
curl http://localhost:8081/api/accounts/1/transactions
```

### Q: 商店账户在哪里？

A: 商店账户是 userId=0 的 MERCHANT 类型账户，在 Bank 服务启动时自动创建。

### Q: 如果 Bank 服务重启，账户数据会丢失吗？

A: 不会。账户数据保存在数据库中（H2），除非删除数据库文件，否则数据会持久化。

---

## 📝 总结

本次改进将 Bank 服务从一个简单的支付模拟器升级为一个**完整的银行账户系统**，不仅满足了老师"构建真实世界软件系统"的要求，还提供了：

1. **完整的账户管理** - 账户创建、查询、余额管理
2. **真实的支付流程** - 余额检查、扣款、转账
3. **完整的交易记录** - 可追溯、可查询
4. **自动化集成** - 用户注册自动创建账户
5. **丰富的 API** - 支持多种查询和操作

这个系统现在更加符合真实世界的银行系统架构，具有良好的扩展性和可维护性！ 🎉


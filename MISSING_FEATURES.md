# 🔍 Place Order 后缺失功能清单

## 需求对照检查

### ✅ 已完成的功能

1. **✅ 仓库库存检查**
   - 当前实现：单仓库场景
   - 位置：`InventoryService.reserveSingle()`

2. **✅ 银行支付集成**
   - 实现：调用 Bank API 进行支付
   - 位置：`OrderService.placeSingleItem()` → `BankClient.pay()`

3. **✅ 配送请求**
   - 实现：支付成功后发送配送请求
   - 位置：`DeliveryClient.createShipment()`

4. **✅ 配送状态回调**
   - 实现：Webhook 接收配送状态更新
   - 位置：`WebhookController` + `DeliveryWebhookService`

5. **✅ 库存更新**
   - 实现：下单时扣减库存
   - 失败时恢复库存

6. **✅ 失败邮件通知**
   - 实现：支付失败时发送邮件

7. **✅ 订单取消**
   - 实现：取消订单、恢复库存、退款

### ❌ 缺失/需要完善的功能

#### 1. ❌ **多仓库订单分配逻辑**

**需求原文**：
> "In case one warehouse cannot fulfill the complete order, then Store application should find the proper warehouses to fulfill the complete order."

**当前状态**：
- 只实现了单仓库场景
- 如果单个仓库库存不足，订单会失败

**需要实现**：
- 查找多个仓库组合来满足订单
- 支持从多个仓库发货
- 为每个仓库创建独立的配送请求

**影响**：
- 🔴 **高优先级** - 这是核心业务需求

---

#### 2. ⚠️ **配送过程邮件通知不完整**

**需求原文**：
> "The customer is notified via email (using the EmailService), when DeliveryCo has picked up the goods (and they're now in their depot), when they're on the delivery truck, and when DeliveryCo claims that the delivery is complete."

**当前状态**：
- 只处理了 `DELIVERED` 和 `LOST` 状态
- 中间状态（PICKUP, IN_TRANSIT, OUT_FOR_DELIVERY）没有发邮件

**需要实现**：
```java
case "PICKUP" -> {
    // 货物已从仓库取走，现在在配送中心
    emailClient.send(..., "Picked Up", "Your order has been picked up from warehouse");
}
case "IN_TRANSIT" -> {
    // 货物在配送车上
    emailClient.send(..., "On Delivery Truck", "Your order is on the way");
}
case "OUT_FOR_DELIVERY" -> {
    // 即将送达
    emailClient.send(..., "Out for Delivery", "Your order will arrive soon");
}
```

**影响**：
- 🟡 **中优先级** - 用户体验相关

---

#### 3. ❌ **前端订单详情页面**

**缺失功能**：
- 查看订单详细信息（商品、数量、价格）
- 显示配送进度（时间线）
- 显示配送状态更新历史

**需要实现**：
- 订单详情 API：`GET /api/orders/{id}/details`
- 配送事件 API：`GET /api/orders/{id}/delivery-events`
- 前端订单详情页面组件

**影响**：
- 🟡 **中优先级** - 用户体验

---

#### 4. ❌ **前端订单状态实时更新**

**缺失功能**：
- 订单状态不会自动刷新
- 用户需要手动刷新页面查看配送更新

**需要实现**：
- 前端轮询：每30秒查询一次订单状态
- 或实现 WebSocket 推送（更高级）

**影响**：
- 🟢 **低优先级** - 可选功能，但能提升体验

---

#### 5. ⚠️ **订单状态不够详细**

**当前状态**：
- 订单只有：CREATED, PAID, FULFILLED, FAILED, CANCELLED, LOST

**需求期望**：
- 应该有更多中间状态来反映配送进度
- 例如：SHIPPED (已发货), IN_TRANSIT (运输中), OUT_FOR_DELIVERY (配送中)

**需要考虑**：
是否在 Order 表增加 `deliveryStatus` 字段，或者只通过 DeliveryEvent 记录

**影响**：
- 🟡 **中优先级** - 业务逻辑完整性

---

#### 6. ❌ **多件商品订单支持**

**当前状态**：
- 只支持单个商品、多个数量
- 需求中说 "no need to implement Shopping Cart"，但应该支持多个不同商品

**需要考虑**：
- 是否需要支持一个订单包含多个不同商品？
- 还是继续保持"一个订单一个商品"？

**影响**：
- 🟢 **低优先级** - 需求说明可以简化

---

#### 7. ⚠️ **失败重试机制**

**缺失功能**：
- 如果 Bank 服务暂时不可用，订单直接失败
- 如果 Delivery 服务暂时不可用，没有重试

**需要实现**：
- 支付失败重试（有限次数）
- 配送请求失败重试
- 或使用消息队列实现异步重试

**影响**：
- 🟡 **中优先级** - 可靠性相关

---

#### 8. ❌ **订单超时处理**

**缺失功能**：
- 如果配送长时间没有状态更新，没有超时处理
- 如果订单创建后长时间 CREATED 状态，没有自动取消

**需要实现**：
- 定时任务检查订单状态
- 超时自动取消或通知

**影响**：
- 🟢 **低优先级** - 边界情况处理

---

## 🎯 优先级排序

### 🔴 必须完成（核心需求）

1. **多仓库订单分配**
   - 这是需求明确要求的
   - 当前只有单仓库会导致功能不完整

### 🟡 应该完成（用户体验）

2. **完整的配送状态邮件通知**
   - PICKUP, IN_TRANSIT, OUT_FOR_DELIVERY 状态通知
   
3. **前端订单详情和进度显示**
   - 让用户能看到订单和配送详情

4. **订单状态细化**
   - 更清晰的状态流转

### 🟢 可选完成（增强功能）

5. **实时状态更新**
   - 轮询或 WebSocket

6. **失败重试机制**
   - 提高可靠性

7. **订单超时处理**
   - 边界情况

---

## 📋 功能实现对照表

| 需求 | 当前状态 | 优先级 | 估计工作量 |
|------|---------|--------|-----------|
| 单仓库订单 | ✅ 完成 | - | - |
| 多仓库订单 | ❌ 缺失 | 🔴 高 | 4-6小时 |
| 银行支付 | ✅ 完成 | - | - |
| 配送请求 | ✅ 完成 | - | - |
| Webhook接收 | ✅ 完成 | - | - |
| DELIVERED邮件 | ✅ 完成 | - | - |
| PICKUP邮件 | ❌ 缺失 | 🟡 中 | 30分钟 |
| IN_TRANSIT邮件 | ❌ 缺失 | 🟡 中 | 30分钟 |
| OUT_FOR_DELIVERY邮件 | ❌ 缺失 | 🟡 中 | 30分钟 |
| 库存更新 | ✅ 完成 | - | - |
| 失败通知 | ✅ 完成 | - | - |
| 订单取消 | ✅ 完成 | - | - |
| 退款 | ✅ 完成 | - | - |
| 前端订单详情 | ❌ 缺失 | 🟡 中 | 2-3小时 |
| 状态实时更新 | ❌ 缺失 | 🟢 低 | 1-2小时 |
| 失败重试 | ❌ 缺失 | 🟡 中 | 3-4小时 |

---

## 🚀 下一步行动计划

### Phase 1: 核心功能（必须完成）

1. **实现多仓库订单分配**
   - 修改 `InventoryService` 
   - 支持多仓库库存查找算法
   - 创建多个配送请求

### Phase 2: 邮件通知完善

2. **添加完整的配送状态邮件**
   - 在 `DeliveryWebhookService` 添加其他状态的邮件通知

### Phase 3: 前端增强

3. **订单详情页面**
   - 后端 API
   - 前端组件

4. **订单状态轮询**
   - 前端定期刷新

### Phase 4: 可靠性增强（可选）

5. **重试机制**
6. **超时处理**

---

## 💡 建议

基于课程演示需求，建议优先完成：

1. ✅ **多仓库订单分配** - 核心业务需求
2. ✅ **完整邮件通知** - 展示完整流程
3. ✅ **前端订单详情** - 用户体验

这样可以完整展示：
- 复杂订单处理逻辑（多仓库）
- 完整的服务间通信（Bank, Delivery, Email）
- 良好的用户体验（详细信息、状态更新）
- 错误处理和补偿机制（已完成）

---

## 📊 当前完成度

- **核心功能**: 80% （缺多仓库）
- **邮件通知**: 50% （缺中间状态）
- **前端功能**: 60% （缺详情页）
- **可靠性**: 70% （缺重试机制）

**总体完成度**: ~65%


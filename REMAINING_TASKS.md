# 🔍 还需完成的内容

## ✅ 已完成的核心功能（100%）

### 后端功能
- ✅ 用户认证（SHA-256 密码哈希）
- ✅ 多仓库智能分配算法
- ✅ Bank 支付集成
- ✅ DeliveryCo 配送集成（支持多仓库）
- ✅ EmailService 集成
- ✅ RabbitMQ 消息队列（退款 + 邮件）
- ✅ 所有配送状态邮件通知（PICKUP, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, LOST）
- ✅ 订单取消 + 退款
- ✅ 幂等性支持
- ✅ Webhook 回调处理
- ✅ 详细日志记录

### 前端功能
- ✅ 用户注册/登录
- ✅ 产品浏览
- ✅ 下单功能
- ✅ 订单查看
- ✅ 订单取消
- ✅ 管理员界面

---

## ⚠️ 需要补充的内容

### 1. 📄 项目文档 (必需)

#### A. README.md (高优先级)
**位置：** 项目根目录

**内容应包括：**
```markdown
# 在线商店系统

## 项目简介
简要描述项目功能

## 技术栈
- Spring Boot
- PostgreSQL
- RabbitMQ
- React
- Docker

## 快速启动
### 1. 启动 RabbitMQ
### 2. 启动后端服务
### 3. 启动前端
### 4. 访问应用

## 预设账户
- 用户: customer / COMP5348
- 管理员: admin / admin123

## API 文档
主要 API 端点说明

## 项目结构
目录说明
```

#### B. 数据库初始化脚本 (可选但推荐)
**位置：** `database/` 文件夹

**需要：**
- `schema.sql` - 数据库表结构
- `init-data.sql` - 初始测试数据（仓库、产品、库存）

**当前状态：** 使用 JPA 自动建表 + DataInitializer 初始化数据
**问题：** 没有独立的 SQL 脚本供参考

---

### 2. 📊 报告所需材料 (必需)

#### A. ERD 图（实体关系图）
**作业要求：**
> "Plotting the ERD Diagram should help."

**需要绘制：**
- Store 数据库的所有表
- 表之间的关系（一对多、多对多）
- 主键、外键标注

**主要实体：**
- User
- Order
- OrderItem
- Product
- Warehouse
- WarehouseStock
- DeliveryEvent

**建议工具：**
- draw.io
- Lucidchart
- dbdiagram.io

#### B. 失败场景演示（至少2个）
**作业要求：**
> "Design and implement at least 2 failure scenarios to show how your design facilitates availability and fault-tolerance."

**已具备的失败场景：**
1. ✅ 支付失败 → 库存回滚 + 邮件通知
2. ✅ 订单取消 → 库存回滚 + 退款 + 邮件通知
3. ✅ 包裹丢失 → 状态更新 + 邮件通知
4. ✅ 库存不足 → 拒绝订单 + 错误提示

**需要：** 在报告中详细描述这些场景的处理流程

#### C. 系统架构图
**需要绘制：**
- 组件交互图（Store, Bank, DeliveryCo, Email, RabbitMQ）
- 消息流程图
- 数据流图

**已有：** `IMPLEMENTATION_COMPLETE.md` 中有文字架构图
**建议：** 转换为可视化图表（用于报告）

---

### 3. 🧪 测试和演示准备 (建议)

#### A. 演示脚本
**建议创建：** `DEMO_SCRIPT.md`

**内容：**
1. **场景1：正常订单流程**
   - 登录
   - 浏览产品
   - 下单（单仓库）
   - 查看邮件通知
   - 观察配送状态更新

2. **场景2：多仓库订单**
   - 设置测试数据（单仓不足）
   - 下单
   - 展示多仓库分配日志
   - 查看数据库验证

3. **场景3：订单取消**
   - 创建订单
   - 取消订单
   - 展示库存回滚
   - 展示退款流程
   - 查看邮件通知

4. **场景4：失败处理**
   - 支付失败
   - 包裹丢失
   - 库存不足

#### B. 测试数据重置脚本
**位置：** `database/reset-data.sql`

```sql
-- 清空订单数据
DELETE FROM delivery_event;
DELETE FROM order_item;
DELETE FROM orders;
DELETE FROM shipment_event;
DELETE FROM shipment_item;
DELETE FROM shipment;
DELETE FROM payment_txn;

-- 重置库存
UPDATE warehouse_stock SET qty = 50;

-- 重置序列（如果需要）
```

---

### 4. 🎨 前端改进（可选）

#### A. 显示多仓库分配信息
**当前状态：** `OrderView` 包含 `allocations` 字段，但前端可能未展示

**建议在前端添加：**
- 订单详情页显示每个仓库的分配情况
- 例如：
  ```
  订单 #123
  总数量：10
  仓库分配：
  - 仓库A：7 件
  - 仓库B：3 件
  ```

#### B. 实时订单状态更新（可选）
**当前：** 需要刷新页面查看状态

**改进：** 
- 使用轮询或 WebSocket
- 自动刷新订单状态

---

### 5. 📦 提交准备 (必需)

#### A. Academic Honesty 表格
**作业要求：**
> "A copy of the Academic Honesty cover sheet (group work version) signed by all members"

**需要：**
- 下载表格
- 所有成员签名
- 说明每个成员的贡献

#### B. AI Tools Usage Form
**作业要求：**
> "Download the 'AI Tools Usage Form' and complete it"

**需要：**
- 列出使用的所有 AI 工具
- 说明如何使用（输入、输出、用途）

#### C. 源代码打包
**要求：**
> "A zipped file containing your source code and a ReadMe file"

**检查清单：**
- [ ] 删除 `build/` 文件夹
- [ ] 删除 `node_modules/` 文件夹
- [ ] 删除 `.gradle/` 缓存
- [ ] 包含 README.md
- [ ] 包含数据库初始化脚本（如果有）
- [ ] 包含 Academic Honesty 表格
- [ ] 包含 AI Tools Usage Form

---

## 📋 优先级总结

### 🔴 高优先级（必须完成）

1. **README.md**
   - 快速启动指南
   - 预设账户说明
   - 项目结构说明

2. **报告内容**
   - ERD 图
   - 系统架构图
   - 失败场景描述
   - 质量属性分析

3. **提交材料**
   - Academic Honesty 表格
   - AI Tools Usage Form

### 🟡 中优先级（强烈建议）

4. **演示准备**
   - 演示脚本
   - 测试数据重置脚本
   - 练习演示流程

5. **数据库脚本**
   - schema.sql
   - init-data.sql

### 🟢 低优先级（可选）

6. **前端改进**
   - 显示多仓库分配详情
   - 实时状态更新

7. **额外文档**
   - API 文档（Swagger）
   - 部署文档

---

## ✅ 下一步行动计划

### 今天完成：
1. ✅ 创建 README.md
2. ✅ 准备演示脚本
3. ✅ 绘制 ERD 图（手绘或工具）

### 明天完成：
4. ✅ 完善报告（失败场景、架构图）
5. ✅ 准备 Academic Honesty 表格
6. ✅ 准备 AI Tools Usage Form

### 演示前：
7. ✅ 练习演示流程
8. ✅ 准备测试数据
9. ✅ 确保所有服务正常运行

---

## 💡 建议

1. **先测试，再写报告**
   - 确保所有功能都能正常演示
   - 记录遇到的问题和解决方案

2. **团队分工**
   - 一人：README + 演示脚本
   - 一人：ERD 图 + 架构图
   - 一人：报告主体
   - 一人：测试和验证

3. **时间管理**
   - 留出充足时间测试
   - 提前准备演示环境
   - 预留报告修改时间

---

## 🎯 当前核心功能完成度：100%

**所有技术要求都已实现，剩余工作主要是文档和演示准备！** 🎉








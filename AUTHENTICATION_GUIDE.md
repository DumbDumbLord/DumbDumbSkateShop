# 🔐 Authentication & Registration Guide

## ✅ 已实现的功能

### 后端功能

#### 1. 用户认证 API

**登录接口**
```
POST /api/auth/login
Body: { "username": "string", "password": "string" }
Response: { 
  "userId": 1, 
  "username": "customer", 
  "email": "customer@example.com",
  "role": "CUSTOMER",
  "token": "base64_token"
}
```

**注册接口**
```
POST /api/auth/register
Body: { 
  "username": "string", 
  "password": "string", 
  "email": "string" 
}
Response: Same as login (auto-login after registration)
```

**检查用户名接口**
```
GET /api/auth/check-username?username=xxx
Response: { "exists": true/false }
```

#### 2. 密码安全

✅ **密码哈希存储** - 使用 SHA-256 算法
- 原始密码 → SHA-256 → Base64 编码 → 存入数据库
- 登录时比对哈希值，不存储明文密码
- 实现位置：`SecurityConfig.PasswordEncoder`

#### 3. 默认账户（演示用）

系统启动时自动创建：

**客户账户**
- 用户名: `customer`
- 密码: `COMP5348`
- 角色: CUSTOMER
- 邮箱: customer@example.com

**管理员账户**
- 用户名: `admin`
- 密码: `admin123`
- 角色: ADMIN
- 邮箱: admin@example.com

#### 4. 输入验证

**用户名**
- 必填
- 长度: 3-50 字符
- 唯一性检查

**密码**
- 必填
- 最小长度: 6 字符
- 前端需要确认密码匹配

**邮箱**
- 必填
- 格式验证（含 @ 符号）

### 前端功能

#### 1. 登录页面 (`/login`)

**功能**
- 用户名 + 密码登录
- 表单验证
- 错误提示
- 快速登录按钮（演示用）
- 跳转到注册页面的链接

**登录后路由**
- CUSTOMER → `/user` (用户仪表板)
- ADMIN → `/admin` (管理员面板)

#### 2. 注册页面 (`/register`)

**功能**
- 用户名、邮箱、密码输入
- 确认密码验证
- 实时表单验证
- 用户名重复检查
- 注册成功后自动登录
- 跳转到登录页面的链接

**验证规则**
- 用户名 ≥ 3 字符
- 密码 ≥ 6 字符
- 密码与确认密码必须匹配
- 邮箱格式正确

#### 3. 认证状态管理

使用 React Context API (`AuthContext`)
- 全局用户状态
- localStorage 持久化
- 自动登录（刷新页面保持登录）
- 路由守卫（未登录重定向）

## 📋 满足的课程要求

✅ **用户认证**
- 通过用户名和密码认证 ✓
- 密码哈希存储（SHA-256）✓
- 演示账户 customer/COMP5348 ✓

✅ **用户下单**
- 认证用户可以浏览产品 ✓
- 认证用户可以下单 ✓
- 订单关联到用户ID ✓

## 🚀 使用流程

### 用户注册流程

1. 访问 http://localhost:3000/register
2. 填写表单：
   - 用户名（至少3个字符）
   - 邮箱（有效格式）
   - 密码（至少6个字符）
   - 确认密码
3. 点击"Register"按钮
4. 自动登录并跳转到用户仪表板

### 用户登录流程

1. 访问 http://localhost:3000/login
2. 输入用户名和密码
3. 或使用快速登录按钮（演示用）
4. 登录成功后根据角色跳转：
   - CUSTOMER → 用户仪表板
   - ADMIN → 管理员面板

### 用户下单流程

1. 登录系统
2. 在"Browse Products"页面浏览产品
3. 选择产品并设置数量
4. 点击"Place Order"
5. 系统处理：
   - 检查库存
   - 冻结库存
   - 调用银行支付
   - 创建配送请求
   - 发送邮件通知

## 🔒 安全特性

### 1. 密码安全
- SHA-256 哈希算法
- 不存储明文密码
- 密码最小长度要求

### 2. 输入验证
- 前端验证（用户体验）
- 后端验证（安全保障）
- Jakarta Validation 注解

### 3. Token 认证
- Base64 编码的简单token
- 包含用户ID、用户名、角色
- 存储在 localStorage

### 4. 路由保护
- 未登录用户重定向到登录页
- 非管理员无法访问管理页面
- React Router 路由守卫

## 📂 相关文件

### 后端文件
```
store/src/main/java/com/comp5348/store/
├── model/
│   └── User.java                    # 用户实体
├── repository/
│   └── UserRepository.java          # 用户数据访问
├── dto/
│   ├── LoginRequest.java            # 登录请求
│   ├── LoginResponse.java           # 登录响应
│   └── RegisterRequest.java         # 注册请求
├── service/
│   └── AuthService.java             # 认证服务
├── controller/
│   └── AuthController.java          # 认证控制器
├── config/
│   └── SecurityConfig.java          # 密码加密配置
└── util/
    └── DataInitializer.java         # 初始化默认用户
```

### 前端文件
```
frontend/src/
├── pages/
│   ├── Login.js                     # 登录页面
│   └── Register.js                  # 注册页面
├── context/
│   └── AuthContext.js               # 认证状态管理
├── services/
│   └── api.js                       # API 调用
└── App.js                           # 路由配置
```

## 🧪 测试步骤

### 1. 测试注册功能
```bash
# 启动后端
cd store
gradle bootRun

# 启动前端
cd frontend
npm start
```

访问 http://localhost:3000/register
- 测试用户名重复检查
- 测试密码不匹配
- 测试成功注册

### 2. 测试登录功能
访问 http://localhost:3000/login
- 使用 customer/COMP5348 登录
- 使用 admin/admin123 登录
- 测试错误密码

### 3. 测试下单功能
1. 以 customer 身份登录
2. 浏览产品
3. 选择产品下单
4. 查看订单状态
5. 取消订单

## 🎯 课程要求对照

| 要求 | 实现状态 | 说明 |
|------|---------|------|
| 用户名密码认证 | ✅ | 完整的登录/注册系统 |
| 密码哈希存储 | ✅ | SHA-256 加密 |
| customer/COMP5348 账户 | ✅ | 自动初始化 |
| 用户下单功能 | ✅ | 完整订单流程 |
| 银行支付集成 | ✅ | BankClient 调用 |
| 配送集成 | ✅ | DeliveryClient 调用 |
| 邮件通知 | ✅ | EmailClient 调用 |

## 📝 API 测试示例

### 使用 curl 测试

**注册新用户**
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"test123","email":"test@example.com"}'
```

**登录**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"customer","password":"COMP5348"}'
```

**检查用户名**
```bash
curl http://localhost:8080/api/auth/check-username?username=customer
```

## 🎉 总结

现在系统已经完整实现了：
1. ✅ 用户注册功能
2. ✅ 用户登录功能  
3. ✅ 密码哈希存储
4. ✅ 演示账户自动创建
5. ✅ 用户下单功能
6. ✅ 完整的前后端集成

满足所有课程要求！🎓


# 🐛 调试指南 - Quick Login 和 My Orders 问题

## 问题诊断步骤

### 1. 检查后端服务日志

启动后端后，查看控制台输出，应该能看到：

```
=== Initializing Data ===
Created customer user with ID: 1
Created admin user with ID: 2
```

如果看到 "already exists"，说明用户已创建。

### 2. 测试登录功能

#### 方法1: 使用浏览器控制台测试（推荐）

打开浏览器控制台（F12 → Console），执行：

```javascript
// 测试 customer 登录
fetch('http://localhost:8080/api/auth/login', {
  method: 'POST',
  headers: {'Content-Type': 'application/json'},
  body: JSON.stringify({
    username: 'customer',
    password: 'COMP5348'
  })
})
.then(r => r.json())
.then(data => {
  console.log('Login response:', data);
  // 应该看到 { userId: 1, username: 'customer', ... }
})
.catch(err => console.error('Login error:', err));
```

#### 方法2: 使用 curl 测试

```bash
curl -X POST http://localhost:8080/api/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"customer\",\"password\":\"COMP5348\"}"
```

预期响应：
```json
{
  "userId": 1,
  "username": "customer",
  "email": "customer@example.com",
  "role": "CUSTOMER",
  "token": "..."
}
```

### 3. 检查订单数据

```javascript
// 在浏览器控制台执行
fetch('http://localhost:8080/api/orders?userId=1')
  .then(r => r.json())
  .then(data => console.log('Orders:', data));
```

### 4. 检查数据库

连接到数据库：
```bash
psql -U postgres -d DumbDumbSkateshop
```

检查用户表：
```sql
-- 查看所有用户
SELECT id, username, email, role FROM store.users;

-- 应该看到类似输出：
-- id | username | email                | role
-- ---|----------|----------------------|----------
--  1 | customer | customer@example.com | CUSTOMER
--  2 | admin    | admin@example.com    | ADMIN
```

检查订单表：
```sql
-- 查看所有订单
SELECT id, user_id, status, total_amount, created_at 
FROM store.orders 
ORDER BY id DESC 
LIMIT 10;
```

## 常见问题和解决方案

### 问题1: "Invalid username or password"

**可能原因**：
1. 用户未创建
2. 密码哈希不匹配

**解决方案**：

**选项A**: 重置用户密码（推荐）

```sql
-- 连接数据库
psql -U postgres -d DumbDumbSkateshop

-- 删除现有用户
DELETE FROM store.users WHERE username IN ('customer', 'admin');

-- 重启后端，会自动重新创建
```

**选项B**: 手动创建用户

在后端日志中，找到密码哈希值，然后：
```sql
-- 查看当前密码哈希
SELECT username, password_hash FROM store.users;

-- 如果需要，可以手动更新
-- （但不推荐，让应用自动创建更好）
```

### 问题2: My Orders 显示为空

**可能原因**：
1. 没有创建订单
2. userId 不匹配
3. 前端没有正确传递 userId

**诊断步骤**：

1. 打开浏览器控制台（F12）
2. 查看 Console 标签，应该能看到：
   ```
   Loading orders for user: 1
   Orders loaded: []
   ```

3. 查看 Network 标签：
   - 找到 `/api/orders?userId=1` 请求
   - 查看 Request Headers 是否包含 `X-User-Id: 1`
   - 查看 Response 内容

**测试创建订单**：

```javascript
// 在浏览器控制台，先登录
fetch('http://localhost:8080/api/auth/login', {
  method: 'POST',
  headers: {'Content-Type': 'application/json'},
  body: JSON.stringify({username: 'customer', password: 'COMP5348'})
})
.then(r => r.json())
.then(user => {
  // 保存用户信息
  localStorage.setItem('user', JSON.stringify(user));
  console.log('Logged in as:', user);
  
  // 创建订单
  return fetch('http://localhost:8080/api/orders', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Idempotency-Key': 'test-' + Date.now(),
      'X-User-Id': user.userId
    },
    body: JSON.stringify({productId: 1, quantity: 1})
  });
})
.then(r => r.json())
.then(order => console.log('Order created:', order));
```

### 问题3: 前端无法连接后端

**检查清单**：
- [ ] 后端服务正在运行（http://localhost:8080/api/products 能访问）
- [ ] 前端运行在 http://localhost:3000
- [ ] 浏览器控制台没有 CORS 错误

### 问题4: Quick Login 按钮无响应

**检查 Login.js**：

```javascript
const handleQuickLogin = (user, pass) => {
  setUsername(user);
  setPassword(pass);
  // 需要手动点击登录按钮，或者自动提交
};
```

**改进方案** - 让 Quick Login 自动提交：

在浏览器控制台执行这个来测试自动登录：
```javascript
// 找到登录表单
const form = document.querySelector('form');
// 设置用户名和密码
document.querySelector('input[type="text"]').value = 'customer';
document.querySelector('input[type="password"]').value = 'COMP5348';
// 提交表单
form.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
```

## 完整的测试流程

### 步骤1: 重启后端
```powershell
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :store:bootRun
```

查看日志确认用户已创建。

### 步骤2: 重启前端
```powershell
cd frontend
npm start
```

### 步骤3: 测试登录
1. 打开 http://localhost:3000
2. 输入用户名: `customer`
3. 输入密码: `COMP5348`
4. 点击 Login

**预期**：
- 成功跳转到 `/user` 页面
- 看到产品列表

### 步骤4: 测试创建订单
1. 在 User Dashboard 选择一个产品
2. 设置数量
3. 点击 "Place Order"
4. 等待订单创建成功

### 步骤5: 查看订单
1. 点击 "My Orders" 标签
2. 应该能看到刚创建的订单

## 后端日志示例

正常的登录日志应该是：
```
=== Login Attempt ===
Username: customer
User found - ID: 1, Role: CUSTOMER
Password match: true
Login successful - User ID: 1
```

如果看到：
```
User not found: customer
```
说明用户未创建。

如果看到：
```
Password mismatch for user: customer
```
说明密码不匹配。

## 前端日志示例

打开浏览器控制台，应该能看到：
```
Loading orders for user: 1
Orders loaded: [...]
```

如果订单为空数组 `[]`，说明该用户没有订单。

## 快速修复脚本

如果问题持续，执行以下SQL重置：

```sql
-- 连接数据库
psql -U postgres -d DumbDumbSkateshop

-- 清空所有数据
TRUNCATE TABLE store.orders CASCADE;
TRUNCATE TABLE store.order_item CASCADE;
TRUNCATE TABLE store.users CASCADE;
TRUNCATE TABLE store.warehouse_stock CASCADE;

-- 重启后端，会自动重新初始化
```

## 联系支持

如果以上步骤都无法解决问题，请提供：
1. 后端完整日志（从启动到登录失败）
2. 浏览器控制台截图（Console + Network 标签）
3. 数据库查询结果


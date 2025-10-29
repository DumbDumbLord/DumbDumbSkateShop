# 🔧 故障排查指南

## 问题1: "Registration failed" 错误

### 可能的原因和解决方案

#### 1️⃣ 后端服务未启动
**症状**: 错误信息显示 "Cannot connect to server"

**解决方案**:
```powershell
# 确保在项目根目录
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04

# 启动Store服务
.\gradlew :store:bootRun
```

**验证服务是否启动成功**:
- 看到 "Started StoreApplication" 消息
- 访问 http://localhost:8080/api/products 应该能看到产品列表

#### 2️⃣ 数据库连接失败
**症状**: 后端启动时报错，提到 PostgreSQL 或连接超时

**解决方案**:
```powershell
# 检查PostgreSQL是否运行
# 在Windows服务中找到PostgreSQL并启动

# 或在命令行检查
psql -U postgres -d DumbDumbSkateshop
```

**检查数据库配置**:
```yaml
# store/src/main/resources/application.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/DumbDumbSkateshop
    username: postgres
    password: "cqy12345"  # 确保密码正确
```

#### 3️⃣ 端口被占用
**症状**: 启动时报错 "Port 8080 already in use"

**解决方案**:
```powershell
# 查找占用8080端口的进程
netstat -ano | findstr :8080

# 结束进程（替换PID为实际的进程ID）
taskkill /PID <PID> /F
```

#### 4️⃣ 用户名已存在
**症状**: 错误信息显示 "Username already exists"

**解决方案**: 使用不同的用户名注册

#### 5️⃣ CORS问题
**症状**: 浏览器控制台显示 CORS 错误

**验证**: 检查所有Controller都有：
```java
@CrossOrigin(origins = "http://localhost:3000")
```

## 问题2: Gradle 命令找不到

### 解决方案

❌ **错误做法**:
```powershell
cd store
gradle bootRun  # 错误！
```

✅ **正确做法**:
```powershell
# 在项目根目录
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04
.\gradlew :store:bootRun  # 正确！
```

## 问题3: npm install 权限错误

### 解决方案

**方法1**: 使用管理员权限的PowerShell
1. 右键点击PowerShell
2. 选择"以管理员身份运行"
3. 执行 `npm install`

**方法2**: 修改npm缓存位置
```powershell
npm cache clean --force
npm config set cache "$env:USERPROFILE\AppData\Local\npm-cache" --global
npm install
```

**方法3**: 使用yarn
```powershell
npm install -g yarn
cd frontend
yarn install
yarn start
```

## 快速诊断流程

### 1. 检查后端
```powershell
# 测试Store服务
curl http://localhost:8080/api/products

# 测试认证接口
curl -X POST http://localhost:8080/api/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"customer\",\"password\":\"COMP5348\"}"
```

### 2. 检查前端
打开浏览器控制台（F12），查看：
- Console标签：查看JavaScript错误
- Network标签：查看API请求状态

### 3. 检查数据库
```sql
-- 连接数据库
psql -U postgres -d DumbDumbSkateshop

-- 检查用户表
SELECT * FROM store.users;

-- 检查产品表
SELECT * FROM store.product;
```

## 完整的启动顺序

### 步骤1: 启动数据库
```
确保PostgreSQL服务正在运行
```

### 步骤2: 启动后端服务
```powershell
# 在项目根目录，打开4个终端窗口

# 终端1 - Store (最重要)
.\gradlew :store:bootRun

# 终端2 - Bank
.\gradlew :bank:bootRun

# 终端3 - Delivery
.\gradlew :delivery:bootRun

# 终端4 - Email
.\gradlew :email:bootRun
```

### 步骤3: 启动前端
```powershell
cd frontend
npm start
# 或
yarn start
```

### 步骤4: 验证
访问 http://localhost:3000，应该能看到登录页面

## 常见错误信息对照

| 错误信息 | 可能原因 | 解决方案 |
|---------|---------|---------|
| "Cannot connect to server" | 后端未启动 | 启动后端服务 |
| "Username already exists" | 用户名重复 | 换个用户名 |
| "Invalid username or password" | 密码错误 | 检查密码 |
| "ECONNREFUSED" | 服务未运行 | 启动相应服务 |
| "Port already in use" | 端口被占用 | 关闭占用进程 |
| "Connection refused" | 数据库未启动 | 启动PostgreSQL |

## 日志位置

### 后端日志
- 控制台输出（终端窗口）
- 查找 "ERROR" 或 "Exception" 关键字

### 前端日志
- 浏览器控制台 (F12 → Console)
- 网络请求 (F12 → Network)

## 测试用例

### 测试注册功能
```javascript
// 在浏览器控制台执行
fetch('http://localhost:8080/api/auth/register', {
  method: 'POST',
  headers: {'Content-Type': 'application/json'},
  body: JSON.stringify({
    username: 'testuser',
    password: 'test123',
    email: 'test@example.com'
  })
})
.then(r => r.json())
.then(console.log)
.catch(console.error);
```

### 测试登录功能
```javascript
fetch('http://localhost:8080/api/auth/login', {
  method: 'POST',
  headers: {'Content-Type': 'application/json'},
  body: JSON.stringify({
    username: 'customer',
    password: 'COMP5348'
  })
})
.then(r => r.json())
.then(console.log)
.catch(console.error);
```

## 需要帮助？

1. **检查控制台输出** - 复制完整的错误信息
2. **检查浏览器控制台** - 查看Network标签的请求详情
3. **验证服务状态** - 确保所有服务都在运行
4. **检查数据库连接** - 确保PostgreSQL正常工作

## 重置数据库（最后手段）

如果数据库出现问题，可以重置：

```sql
-- 连接到PostgreSQL
psql -U postgres

-- 删除数据库
DROP DATABASE IF EXISTS "DumbDumbSkateshop";

-- 重新创建
CREATE DATABASE "DumbDumbSkateshop";

-- 重启后端，会自动创建表
```

## 联系信息

如果问题持续存在，请提供：
1. 完整的错误消息
2. 浏览器控制台的截图
3. 后端日志的相关部分
4. 你执行的命令和步骤


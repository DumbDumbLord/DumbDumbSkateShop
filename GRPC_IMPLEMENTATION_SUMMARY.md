# gRPC 实现总结

## 📊 实现内容概览

### ✅ 完成的工作

通过 gRPC 技术实现了 Bank 和 Delivery 服务对 Store 服务的跨数据库数据查询，替代了原来违规的 JdbcTemplate SQL 查询。

---

## 🔧 技术实现

### 1. **Protocol Buffers (protobuf) 定义**

**文件**: `common/src/main/proto/store_service.proto`

定义了 4 个 gRPC 方法：

```protobuf
service StoreService {
  rpc GetUserEmailByOrderId(...) returns (...);  // 查询用户邮箱
  rpc GetOrderStatus(...) returns (...);         // 查询订单状态
  rpc GetOrderInfo(...) returns (...);           // 查询订单信息
  rpc UpdateOrderStatus(...) returns (...);      // 更新订单状态
}
```

**作用**: 
- 定义服务接口和数据结构
- 编译后生成 Java 代码
- 确保客户端和服务器类型一致

---

### 2. **Store 服务 - gRPC Server (服务提供者)**

**文件**: `store/src/main/java/com/comp5348/store/grpc/StoreGrpcServiceImpl.java`

**实现方式**:
```java
@GrpcService  // Spring Boot gRPC 服务注解
public class StoreGrpcServiceImpl extends StoreServiceGrpc.StoreServiceImplBase {
    
    @Override
    public void getUserEmailByOrderId(Request request, StreamObserver<Response> responseObserver) {
        // 1. 从数据库查询订单
        // 2. 从数据库查询用户邮箱
        // 3. 返回结果
    }
}
```

**特点**:
- 继承生成的 `StoreServiceGrpc.StoreServiceImplBase`
- 覆盖 4 个方法
- 使用 Spring Data JPA 访问数据库
- 响应通过 `StreamObserver` 返回

**端口**: 9090 (与 REST API 的 8080 分离)

---

### 3. **Bank 服务 - gRPC Client (服务调用者)**

**文件**: `bank/src/main/java/com/comp5348/bank/client/StoreGrpcClient.java`

**实现方式**:
```java
@Component  // Spring Bean
public class StoreGrpcClient {
    
    @GrpcClient("storeservice")  // 注入 gRPC 客户端
    private StoreServiceGrpc.StoreServiceBlockingStub storeServiceStub;
    
    public Optional<String> getUserEmailByOrderId(Long orderId) {
        // 1. 构建请求
        var request = GetUserEmailRequest.newBuilder().setOrderId(orderId).build();
        
        // 2. 调用 gRPC 方法
        var response = storeServiceStub.getUserEmailByOrderId(request);
        
        // 3. 处理响应
        if (response.getFound()) {
            return Optional.of(response.getEmail());
        }
        return Optional.empty();
    }
}
```

**替换的对象**:
- ❌ 旧: `UserEmailRepository` 使用 JdbcTemplate 跨数据库查询
- ✅ 新: `StoreGrpcClient` 通过 gRPC 调用

**使用位置**: `RefundConsumer.java` - 退款时查询用户邮箱

---

### 4. **Delivery 服务 - gRPC Client (服务调用者)**

**文件**: `delivery/src/main/java/com/comp5348/delivery/client/StoreGrpcClient.java`

**实现方式**: 与 Bank Client 类似，提供 3 个方法：
1. `getOrderStatus()` - 查询订单状态
2. `isPaid()` - 检查订单是否已支付
3. `getOrderInfo()` - 获取订单完整信息（userId, totalAmount, email）
4. `updateOrderStatus()` - 更新订单状态（如 LOST 时设为 CANCELLED）

**替换的对象**:
- ❌ 旧: `OrderStatusRepository` 使用 JdbcTemplate 查询/更新
- ❌ 旧: `OrderInfoRepository` 使用 JdbcTemplate 查询
- ✅ 新: `StoreGrpcClient` 通过 gRPC 调用

**使用位置**: `DeliveryService.java` - 配送过程中查询订单状态和信息

---

## 🌐 通信流程

### gRPC 调用示例：退款查询邮箱

```
┌─────────────┐
│    Store    │  ← 用户取消订单
│   Service   │
└──────┬──────┘
       │ MQ (refund-request-queue)
       │
       ▼
┌─────────────┐
│ Bank Service│  
│             │
│  RefundConsumer  │
│              │
│  1. 调用退款处理
│  2. 需要用户邮箱
│     │
│     ├─ gRPC 调用 ──────────────────┐
│     │                              │
│     ▼                              │
│ StoreGrpcClient                   │
│   getUserEmailByOrderId()         │
│     │                              │
│     └───────── HTTP/2 ────────────►│
│                                   │
│                              ┌─────┴──────┐
│                              │  Store     │
│                              │  Service   │
│                              │            │
│                              │ StoreGrpcServiceImpl
│                              │ getUserEmailByOrderId()
│                              │  ↓
│                              │ Query Database
│                              │  ↓
│                              │ Return email
│                              │            │
│                              └────────────┤
│                                           │
│     ←─────────────────────────────────────┤
│   Response (email)                        │
│                                           │
│  3. 发送邮件通知                          │
│     │                                     │
│     └─ MQ (email-notification-queue)     │
│                                           │
└───────────────────────────────────────────┘
```

---

## 📦 配置说明

### Common 模块配置

**文件**: `common/build.gradle.kts`

```kotlin
plugins { 
    id("com.google.protobuf")  // protobuf 编译插件
}

dependencies {
    implementation("io.grpc:grpc-protobuf:1.60.0")
    implementation("io.grpc:grpc-stub:1.60.0")
}

protobuf {
    // 配置 protoc 编译器和 gRPC 插件
    // 自动生成 Java 代码
}
```

---

### Store 服务配置

**文件**: `store/build.gradle.kts`

```kotlin
dependencies {
    implementation(project(":common"))  // 引用 common 生成的类
    
    // gRPC Server
    implementation("net.devh:grpc-server-spring-boot-starter:2.15.0.RELEASE")
    runtimeOnly("io.grpc:grpc-netty-shaded:1.60.0")
}
```

**文件**: `store/src/main/resources/application.yml`

```yaml
grpc:
  server:
    port: 9090  # gRPC 专用端口
```

**自动行为**:
- Spring Boot 启动时自动扫描 `@GrpcService` 注解
- 在 9090 端口启动 gRPC 服务器
- 将 `StoreGrpcServiceImpl` 注册为可用服务

---

### Bank/Delivery 服务配置

**文件**: `bank/build.gradle.kts` 和 `delivery/build.gradle.kts`

```kotlin
dependencies {
    implementation(project(":common"))  // 引用 common 生成的类
    
    // gRPC Client
    implementation("net.devh:grpc-client-spring-boot-starter:2.15.0.RELEASE")
}
```

**文件**: `application.yml`

```yaml
grpc:
  client:
    storeservice:  # 客户端名称（对应 @GrpcClient 注解中的名称）
      negotiationType: plaintext  # 不加密（开发环境）
      address: static://localhost:9090  # Store 服务地址
```

**自动行为**:
- Spring Boot 启动时自动连接到 Store 服务
- 注入到使用 `@GrpcClient` 注解的字段
- 提供类型安全的客户端 Stub

---

## 🔄 代码生成流程

### 1. Proto 文件编译

```
common/src/main/proto/store_service.proto
          ↓
   [protoc 编译器]
          ↓
┌─────────────────────────┐
│ 生成的 Java 代码：       │
│                         │
│ StoreServiceGrpc.java   │ ← 服务基类和 Stub
│ StoreServiceOuterClass  │ ← 请求/响应类
│  .java                  │
└─────────────────────────┘
          ↓
[打包到 common.jar]
          ↓
┌─────────────────────────┐
│ 其他模块引用             │
│ Bank, Delivery, Store   │
└─────────────────────────┘
```

### 2. 编译时机

- IDE 刷新 Gradle 项目时自动编译
- 命令行执行 `gradle build` 时编译
- `gradle generateProto` 手动触发

---

## 🆚 对比：旧方式 vs 新方式

### 旧方式：JdbcTemplate 跨数据库查询 ❌

```java
// bank/src/main/java/com/comp5348/bank/repo/UserEmailRepository.java
@Repository
public class UserEmailRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    public Optional<String> findEmailByOrderId(Long orderId) {
        // ❌ 直接跨数据库写 SQL
        String sql = "select u.email from store.orders o " +
                     "join store.users u on u.id = o.user_id " +
                     "where o.id = ?";
        return jdbcTemplate.query(sql, ...);
    }
}
```

**问题**:
- ❌ 违反"不直接使用 SQL 查询"的要求
- ❌ 服务间紧耦合
- ❌ 没有类型检查
- ❌ 难以测试和维护

---

### 新方式：gRPC 服务调用 ✅

```java
// bank/src/main/java/com/comp5348/bank/client/StoreGrpcClient.java
@Component
public class StoreGrpcClient {
    @GrpcClient("storeservice")
    private StoreServiceGrpc.StoreServiceBlockingStub storeServiceStub;
    
    public Optional<String> getUserEmailByOrderId(Long orderId) {
        // ✅ 类型安全的调用
        var request = GetUserEmailRequest.newBuilder()
            .setOrderId(orderId).build();
        var response = storeServiceStub.getUserEmailByOrderId(request);
        return Optional.ofNullable(response.getEmail());
    }
}
```

**优点**:
- ✅ 符合 Spring Boot 实践
- ✅ 服务间松耦合
- ✅ 编译期类型检查
- ✅ 更易测试与维护
- ✅ 性能更好（HTTP/2 + 二进制）

---

## 🎯 三种通信方式对比

| 方式 | 使用场景 | 调用方式 | 特点 |
|------|---------|---------|------|
| **REST API** | 支付、退款、账户管理 | Store → Bank (HTTP POST) | 同步、易理解、支持 JSON |
| **gRPC** | 数据查询（邮箱、状态、信息） | Bank/Delivery → Store (gRPC) | 高性能、类型安全、二进制 |
| **RabbitMQ** | 异步处理（配送、邮件） | Store → Bank/Delivery/Email | 解耦、可靠、支持失败重试 |

---

## ✅ 实现结果

### 删除的文件
1. ❌ `bank/src/main/java/com/comp5348/bank/repo/UserEmailRepository.java`
2. ❌ `delivery/src/main/java/com/comp5348/delivery/repo/OrderStatusRepository.java`
3. ❌ `delivery/src/main/java/com/comp5348/delivery/repo/OrderInfoRepository.java`

### 新增的文件
1. ✅ `common/src/main/proto/store_service.proto` - 服务定义
2. ✅ `store/src/main/java/com/comp5348/store/grpc/StoreGrpcServiceImpl.java` - Server
3. ✅ `bank/src/main/java/com/comp5348/bank/client/StoreGrpcClient.java` - Client
4. ✅ `delivery/src/main/java/com/comp5348/delivery/client/StoreGrpcClient.java` - Client

### 修改的文件
- `common/build.gradle.kts` - protobuf 配置
- `store/build.gradle.kts` - gRPC Server 依赖
- `store/application.yml` - gRPC 端口
- `bank/build.gradle.kts` - gRPC Client 依赖
- `bank/application.yml` - gRPC Client 配置
- `bank/service/RefundConsumer.java` - 使用 gRPC Client
- `delivery/build.gradle.kts` - gRPC Client 依赖
- `delivery/application.yml` - gRPC Client 配置
- `delivery/service/DeliveryService.java` - 使用 gRPC Client

---

## 🎉 最终状态

**完全合规** ✅

- ✅ 无 JdbcTemplate 跨数据库查询
- ✅ 无直接 SQL 查询
- ✅ 服务间通过 API 调用
- ✅ 数据持久化
- ✅ gRPC + REST + MQ 三种通信方式
- ✅ 符合微服务架构原则

**项目达到真实世界软件系统标准！** 🚀



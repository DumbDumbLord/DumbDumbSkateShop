# 如何修复 gRPC 编译错误

## 🔧 修复步骤

### 1. 刷新 Gradle 项目

**如果使用 IntelliJ IDEA**:
1. 打开右侧 **Gradle** 面板
2. 点击 **刷新图标** 🔄
3. 等待下载依赖和代码生成完成

**如果使用 VS Code**:
1. 按 `Ctrl+Shift+P` (Windows) 或 `Cmd+Shift+P` (Mac)
2. 输入: `Java: Clean Java Language Server Workspace`
3. 重启 VS Code

**如果使用命令行**:
```bash
# Windows
gradlew.bat clean build

# Linux/Mac
./gradlew clean build
```

### 2. 手动触发代码生成（如果仍然报错）

```bash
# Windows PowerShell
cd common
..\gradlew.bat clean build

# 或者使用 Git Bash
cd common
../gradlew clean build
```

### 3. 验证生成的文件

检查以下文件是否已生成：
```
common/build/generated/source/proto/main/
├── grpc/com/comp5348/common/grpc/
│   └── StoreServiceGrpc.java          ← 应该存在
└── java/com/comp5348/common/grpc/
    └── StoreServiceOuterClass.java    ← 应该存在
```

如果这些文件不存在，说明 protobuf 编译失败。

---

## 📋 依赖检查清单

确保以下依赖已添加：

### ✅ Common 模块 (`common/build.gradle.kts`)
```kotlin
plugins { 
    id("com.google.protobuf")
}

dependencies {
    implementation("io.grpc:grpc-netty-shaded:1.60.0")
    implementation("io.grpc:grpc-protobuf:1.60.0")
    implementation("io.grpc:grpc-stub:1.60.0")
}
```

### ✅ Store 服务 (`store/build.gradle.kts`)
```kotlin
dependencies {
    implementation(project(":common"))
    implementation("net.devh:grpc-server-spring-boot-starter:2.15.0.RELEASE")
}
```

### ✅ Bank 服务 (`bank/build.gradle.kts`)
```kotlin
dependencies {
    implementation(project(":common"))
    implementation("net.devh:grpc-client-spring-boot-starter:2.15.0.RELEASE")
}
```

### ✅ Delivery 服务 (`delivery/build.gradle.kts`)
```kotlin
dependencies {
    implementation(project(":common"))
    implementation("net.devh:grpc-client-spring-boot-starter:2.15.0.RELEASE")
}
```

---

## 🚨 常见错误

### 错误 1: `GrpcClient cannot be resolved to a type`
**原因**: gRPC Client 依赖未加载
**解决**: 刷新 Gradle 项目

### 错误 2: `StoreServiceGrpc cannot be resolved`
**原因**: proto 代码未生成
**解决**: 运行 `gradlew :common:clean :common:build`

### 错误 3: `GrpcService cannot be resolved to a type`
**原因**: gRPC Server 依赖未加载
**解决**: 刷新 Gradle 项目

---

## ✅ 验证修复

刷新后，检查 IDE 中是否还有红色错误标记。如果代码不再报错，说明已修复成功！


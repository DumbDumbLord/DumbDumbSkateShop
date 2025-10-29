plugins {
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    java
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter") // 包含 scheduling 支持
    testImplementation("org.springframework.boot:spring-boot-starter-test")

}


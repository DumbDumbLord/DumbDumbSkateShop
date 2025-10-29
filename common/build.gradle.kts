plugins { java }
// 如需共享 DTO/工具，可以在这里加依赖

dependencies {
    // 在 common 中未应用 Spring Boot 插件，需要显式指定 Lombok 版本
    val lombokVersion = "1.18.32"
    compileOnly("org.projectlombok:lombok:$lombokVersion")
    annotationProcessor("org.projectlombok:lombok:$lombokVersion")
}


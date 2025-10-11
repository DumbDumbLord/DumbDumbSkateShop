plugins {
    java
    id("org.springframework.boot") version "3.5.6"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.comp5348"
version = "0.0.1-SNAPSHOT"

allprojects {
    repositories { mavenCentral() }
}

subprojects {
    apply(plugin = "io.spring.dependency-management")

    // Unify Java version and test platform
    tasks.withType<JavaCompile> {
        sourceCompatibility = "17"
        targetCompatibility = "17"
        options.encoding = "UTF-8"
    }
    tasks.withType<Test> {
        useJUnitPlatform()
    }
}


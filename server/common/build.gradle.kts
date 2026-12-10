plugins {
    id("java-conventions")
    alias(libs.plugins.protobuf)
    kotlin("jvm")
    kotlin("plugin.serialization")
}

val protocolDirs = listOf(file("../../protobuf/client"), file("../../protobuf/rpc"))
val protocolSources = protocolDirs.map { dir ->
    fileTree(dir) {
        include("**/*.proto")
    }
}

tasks.processResources {
    from(protocolSources)
}

dependencies {
    api(kotlin("reflect"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    api(libs.kotlinx.datetime)
    api(libs.kaml)
    api(libs.reflections)
    api("com.google.code.gson:gson:2.11.0")
    api(libs.io.github.oshai.kotlin.logging.jvm)

    // 日志（SLF4J 2.0.16 + Log4j2 2.24.1）
    api(libs.slf4j.api)
    implementation(libs.log4j.core)
    runtimeOnly(libs.log4j.slf4j2.impl)
    runtimeOnly(libs.log4j.layout.template.json)

    // MongoDB 协程驱动与 bson-kotlinx（5.5.1，对齐 SimpleKtActor）
    api(libs.mongodb.driver.kotlin.coroutine)
    api(libs.mongodb.driver.core)
    api(libs.bson)
    api(project(":bson-kotlinx"))

    // Nacos 3.1.0（pure 分类器，对齐 SimpleKtActor）
    api(libs.nacos.client) {
        artifact {
            classifier = "pure"
        }
    }
    api(libs.nacos.common)
    api(libs.nacos.api)

    // Netty 4.1.112.Final
    api(libs.io.netty.netty.all)

    // Ktor 3.3.3（供 Portal HTTP 封装使用，对齐 SimpleKtActor）
    api(platform(libs.ktor.bom))
    api("io.ktor:ktor-server-core-jvm")
    api("io.ktor:ktor-server-netty-jvm")
    api("io.ktor:ktor-server-resources")
    api("io.ktor:ktor-server-content-negotiation")
    api("io.ktor:ktor-serialization-kotlinx-json")

    // Protobuf 4.33.0 + gRPC 1.68.1 / gRPC-Kotlin 1.4.1
    api(libs.com.google.protobuf.protobuf.java)
    api(libs.com.google.protobuf.protobuf.java.util)
    api(libs.com.google.protobuf.protobuf.kotlin)
    api(libs.grpc.kotlin.stub)
    api(libs.grpc.protobuf)
    api(libs.grpc.services)
    api(libs.grpc.netty.shaded)

    testImplementation(kotlin("test-junit5"))
    testImplementation(libs.kotlinx.coroutines.test)

    configurations.configureEach {
        exclude(group = "commons-logging", module = "commons-logging")
        exclude(group = "ch.qos.logback", module = "logback-classic")
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logging")
    }
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:${libs.versions.protobuf.get()}"
    }
    plugins {
        create("grpc") {
            artifact = "io.grpc:protoc-gen-grpc-java:${libs.versions.grpc.asProvider().get()}"
        }
        create("grpckt") {
            artifact = "io.grpc:protoc-gen-grpc-kotlin:${libs.versions.grpc.kotlin.get()}:jdk8@jar"
        }
    }
    generateProtoTasks {
        ofSourceSet("main").forEach { task ->
            task.addSourceDirs(files(protocolSources))
        }
        all().forEach { task ->
            task.addIncludeDir(files(protocolDirs))
            task.plugins {
                create("grpc")
                create("grpckt")
            }
            task.builtins {
                create("kotlin")
            }
        }
    }
}

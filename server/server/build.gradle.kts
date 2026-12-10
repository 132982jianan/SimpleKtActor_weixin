plugins {
    id("java-conventions")
    kotlin("jvm")
    kotlin("plugin.serialization")
    application
}

dependencies {
    implementation(libs.kotlinx.cli)
    implementation(project(":common"))
    implementation(project(":portal"))
    implementation(project(":game"))
    implementation(project(":center"))
    implementation(project(":chat"))

    testImplementation(kotlin("test-junit5"))
    testImplementation(libs.log4j.core)

    configurations.configureEach {
        exclude(group = "commons-logging", module = "commons-logging")
        exclude(group = "ch.qos.logback", module = "logback-classic")
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logging")
    }
}

application {
    mainClass.set("chat.ApplicationKt")
    applicationDefaultJvmArgs = listOf(
        "-Dcom.google.protobuf.use_unsafe_pre22_gencode",
    )
}

distributions {
    main {
        distributionBaseName.set("server")
    }
}

tasks.jar {
    archiveFileName.set("server.jar")
    manifest {
        attributes["Main-Class"] = "chat.ApplicationKt"
        attributes["Class-Path"] = configurations.runtimeClasspath.get().files
            .joinToString(" ") { "../lib/${it.name}" }
    }
}

tasks.startScripts {
    classpath = files(tasks.jar)
}

tasks.distZip {
    enabled = false
}

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension.set("tar.gz")
}

tasks.run {
    systemProperty("log.console.level", "DEBUG")
}

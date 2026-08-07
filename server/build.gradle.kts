plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    application
    id("com.gradleup.shadow")
}

group = "com.mando"
version = "1.0.0"

application {
    mainClass.set("com.mando.server.MainKt")
    applicationDefaultJvmArgs = listOf("-Dfile.encoding=UTF-8")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation("io.ktor:ktor-server-core:3.1.2")
    implementation("io.ktor:ktor-server-websockets:3.1.2")
    implementation("io.ktor:ktor-server-netty:3.1.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("net.java.dev.jna:jna:5.16.0")
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveFileName.set("mando-server.jar")
    manifest {
        attributes["Main-Class"] = "com.mando.server.MainKt"
    }
    from(sourceSets.main.get().output)
    dependsOn(tasks.jar)
}

distributions {
    main {
        contents {
            from("src/main/resources") {
                into("/")
            }
        }
    }
}

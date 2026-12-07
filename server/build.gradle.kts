import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Studio host. Embedded by the desktop app on the JVM, standalone `parity-server` binary on native.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    listOf(linuxX64(), macosArm64(), macosX64(), mingwX64()).forEach { target ->
        target.binaries.executable {
            baseName = "parity-server"
            entryPoint = "dev.paritylens.server.main"
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(libs.kotlinx.coroutines.core)
            api(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.websockets)
            implementation(libs.ktor.server.content.negotiation)
            implementation(libs.ktor.server.cors)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        jvmMain.dependencies {
            implementation(libs.slf4j.simple)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.server.test.host)
            implementation(libs.ktor.client.websockets)
        }
    }
}

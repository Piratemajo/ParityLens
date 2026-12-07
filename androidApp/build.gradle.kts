import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// AGP 9 won't apply com.android.application to a KMP module, hence the separate app module.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.paritylens.demo.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.paritylens.demo"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures {
        compose = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":demo"))
    implementation(libs.compose.runtime)
    implementation(libs.androidx.activity.compose)
}

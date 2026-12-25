
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "app"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.maikots.seriesflix.view"
        minSdk = 23
        targetSdk = 37

        versionCode = 1
        versionName = "1.0"
    }
    
    buildTypes {
        debug {
            isDebuggable = true      // ⬅️ precisa estar true pro run-as funcionar
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(
            org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        )
    }
}

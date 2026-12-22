plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val soBan = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "vn.dat.cardash"
    compileSdk = 34

    defaultConfig {
        applicationId = "vn.dat.cardash"
        minSdk = 24
        // Màn hình xe chạy Android 10 (API 29)
        targetSdk = 29
        versionCode = soBan
        versionName = "1.0.$soBan"
    }

    // Khóa ký cố định: cài bản mới đè lên bản cũ không cần gỡ
    signingConfigs {
        create("coDinh") {
            storeFile = file("cardash.keystore")
            storePassword = "cardash"
            keyAlias = "cardash"
            keyPassword = "cardash"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("coDinh")
        }
        getByName("debug") { signingConfig = signingConfigs.getByName("coDinh") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

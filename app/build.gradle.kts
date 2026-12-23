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
        targetSdk = 29            // màn hình xe chạy Android 10
        versionCode = soBan
        versionName = "2.0.$soBan"
    }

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
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { abortOnError = false; checkReleaseBuilds = false }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}

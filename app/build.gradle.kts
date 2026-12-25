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
        versionName = "3.0.$soBan"
        // Chỉ bản chạy máy ảo mới được mở trang http://localhost để thử video; bản cài trên xe thì không.
        manifestPlaceholders["chuaMaHoa"] = project.hasProperty("mayAo").toString()
        // Chỉ đóng gói thư viện bản đồ cho chip ARM của màn hình xe; -PmayAo thêm x86_64 để chạy máy ảo kiểm tra.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            if (project.hasProperty("mayAo")) abiFilters += "x86_64"
        }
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
    implementation("org.maplibre.gl:android-sdk:11.5.1")   // bản đồ OpenStreetMap, nhẹ, không cần khóa
    implementation("com.squareup.okhttp3:okhttp:4.12.0")   // cùng bản MapLibre đang dùng
}

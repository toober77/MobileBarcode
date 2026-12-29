plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    id("com.github.toober77.appupdater.android-app")
}

// 發行管道、正式版簽章、releaseGithub／releasePlay 與 Play Manifest 檢查由 AppUpdater 共用外掛提供
appUpdaterApp {
    signingPropertiesPath.set("/home/box/keystores/mobilebarcode-release.properties")
    signingPropertiesEnvVar.set("MOBILEBARCODE_SIGNING_PROPERTIES")
}

android {
    namespace = "com.github.toober77.mobilebarcode"

    defaultConfig {
        applicationId = "com.github.toober77.mobilebarcode"
        minSdk = 26
        versionCode = 11
        versionName = "1.7.2-test"
    }

    buildTypes {
        release {
            // 尚未在實機驗證 R8 縮減，先關閉以求穩定
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    debugImplementation(libs.compose.ui.tooling)

    // 共用更新元件 AppUpdater（git submodule）
    // GitHub 版：查 GitHub Release + 下載 APK + 安裝
    "githubImplementation"(project(":updater-github"))
    // Play 版：Google Play 應用程式內更新，或打開 Play 商店頁（不含 APK 下載與安裝權限）
    "playImplementation"(project(":updater-play"))
    implementation(project(":updater-compose"))
}

import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.github.toober77.mobilebarcode"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.github.toober77.mobilebarcode"
        minSdk = 26
        targetSdk = 35
        versionCode = 10
        versionName = "1.7.1"
    }

    // 發行管道：github（含 GitHub Releases 檢查更新）與 play（Google Play，不含自我更新）
    flavorDimensions += "distribution"
    productFlavors {
        create("github") { dimension = "distribution" }
        create("play") { dimension = "distribution" }
    }

    // 正式版簽章：從 repo 外的 properties 檔（或環境變數）讀取；找不到時不設定，專案仍可建置。
    val releaseSigningFile = file(
        System.getenv("MOBILEBARCODE_SIGNING_PROPERTIES")
            ?: "/home/box/keystores/mobilebarcode-release.properties"
    )
    val releaseSigning = Properties().apply {
        if (releaseSigningFile.isFile) releaseSigningFile.inputStream().use { load(it) }
    }
    fun signingValue(key: String, env: String): String? =
        System.getenv(env) ?: releaseSigning.getProperty(key)
    val releaseStoreFile = signingValue("storeFile", "MOBILEBARCODE_STORE_FILE")

    signingConfigs {
        if (releaseStoreFile != null && file(releaseStoreFile).isFile) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = signingValue("storePassword", "MOBILEBARCODE_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "MOBILEBARCODE_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "MOBILEBARCODE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // 尚未在實機驗證 R8 縮減，先關閉以求穩定
            isMinifyEnabled = false
            signingConfigs.findByName("release")?.let { signingConfig = it }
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
}

// 建議的便利指令：APK 給 GitHub、bundle 給 Play
tasks.register("releaseGithub") {
    group = "build"
    description = "建置 GitHub 版 APK"
    dependsOn("assembleGithubRelease")
}
tasks.register("releasePlay") {
    group = "build"
    description = "建置 Play 版 AAB"
    dependsOn("bundlePlayRelease")
}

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
        versionCode = 7
        versionName = "1.6.0"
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
    // 單元測試使用真正的 org.json（Android 內建版本在 JVM 測試中只是空殼）；只有 github 版的更新測試需要
    "testGithubImplementation"(libs.org.json)
    debugImplementation(libs.compose.ui.tooling)
}

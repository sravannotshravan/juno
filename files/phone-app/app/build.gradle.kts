plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
val signing = file(System.getProperty("user.home") + "/.local/share/qwen-mail-link/android-signing")
android {
    namespace = "local.qwen.chat"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "local.qwen.mail"; minSdk = 29; targetSdk = 36; versionCode = 24; versionName = "4.1.4"
        ndk { abiFilters += (findProperty("abis") as String? ?: "arm64-v8a").split(",") }
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    packaging { jniLibs { useLegacyPackaging = true }; dex { useLegacyPackaging = true }; resources { excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "win32-*/**", "linux-*/**", "darwin-*/**") } }
    signingConfigs {
        if (signing.exists()) create("own") {
            val pw = signing.resolve("password").readText().trim()
            storeFile = signing.resolve("key.p12"); storePassword = pw; keyAlias = "qwenmail"; keyPassword = pw
        }
    }
    buildTypes { release { isMinifyEnabled = false; signingConfig = signingConfigs.findByName("own") } }
    lint { checkReleaseBuilds = false }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("computer.iroh:iroh-android:2.0.0")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}

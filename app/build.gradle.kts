plugins {
    alias(libs.plugins.android.application)
}

// 读取密钥配置文件 (手动解析，避免 java.util.Properties 在 Kotlin DSL 中不可用)
val secretsFile = rootProject.file("secrets.properties")
val secrets = mutableMapOf<String, String>()
if (secretsFile.exists()) {
    secretsFile.forEachLine { line ->
        val trimmed = line.trim()
        if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && trimmed.contains("=")) {
            val eqIndex = trimmed.indexOf("=")
            val key = trimmed.substring(0, eqIndex).trim()
            val value = trimmed.substring(eqIndex + 1).trim()
            secrets[key] = value
        }
    }
}

fun getSecret(key: String, default: String = ""): String {
    return secrets[key] ?: default
}

android {
    namespace = "com.example.aiflower"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.aiflower"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 将密钥注入 BuildConfig
        buildConfigField("String", "BAIDU_API_KEY", "\"${getSecret("baidu.api.key")}\"")
        buildConfigField("String", "BAIDU_SECRET_KEY", "\"${getSecret("baidu.secret.key")}\"")
        buildConfigField("String", "DEEPSEEK_API_KEY", "\"${getSecret("deepseek.api.key")}\"")
        buildConfigField("String", "PEXELS_API_KEY", "\"${getSecret("pexels.api.key")}\"")
        buildConfigField("String", "WECHAT_APP_ID", "\"${getSecret("wechat.app.id")}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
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
        isCoreLibraryDesugaringEnabled = false
    }

    tasks.withType<JavaCompile> {
        options.compilerArgs.add("-Xlint:deprecation")
    }
}

dependencies {
    // AndroidX
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // CameraX
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    // Network
    implementation(libs.okhttp)
    implementation(libs.gson)

    // Image
    implementation(libs.glide)

    // Test
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

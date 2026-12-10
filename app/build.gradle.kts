plugins {
    id("com.android.application")
}

// 固定签名：所有版本用同一套 keystore，保证能覆盖安装（不必卸载）
android {
    namespace = "com.pcwatch.app"
    compileSdk = 34

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.pcwatch.app"
        minSdk = 24
        targetSdk = 34
        // 联盟 Key：构建时从环境变量注入，不写进源码、不进仓库
        buildConfigField("String", "JD_APPKEY", "\"${System.getenv("JD_APPKEY") ?: ""}\"")
        buildConfigField("String", "JD_SECRET", "\"${System.getenv("JD_SECRET") ?: ""}\"")
        buildConfigField("String", "TB_APPKEY", "\"${System.getenv("TB_APPKEY") ?: ""}\"")
        buildConfigField("String", "TB_SECRET", "\"${System.getenv("TB_SECRET") ?: ""}\"")
        buildConfigField("String", "TB_ADZONE", "\"${System.getenv("TB_ADZONE") ?: ""}\"")
        buildConfigField("String", "PDD_CLIENT_ID", "\"${System.getenv("PDD_CLIENT_ID") ?: ""}\"")
        buildConfigField("String", "PDD_SECRET", "\"${System.getenv("PDD_SECRET") ?: ""}\"")
        // 每次 CI 构建自增，安装器才认作"新版本"可覆盖
        versionCode = (System.getenv("BUILD_NUMBER") ?: "1").toInt()
        versionName = "1.0.${System.getenv("BUILD_NUMBER") ?: "1"}"
    }

    signingConfigs {
        create("stable") {
            storeFile = file("../keystore/haowu.jks")
            storePassword = "haowu2026"
            keyAlias = "haowu"
            keyPassword = "haowu2026"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("stable")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("stable")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

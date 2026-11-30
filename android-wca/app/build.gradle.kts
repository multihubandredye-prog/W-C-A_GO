plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.wca.independente"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.wca.independente"
        minSdk = 26
        targetSdk = 35
        versionCode = 28
        versionName = "1.0-dev28"
    }
    signingConfigs {
        create("wcaRelease") {
            val path = System.getenv("WCA_APK_KEYSTORE_PATH")
            val storePass = System.getenv("WCA_APK_STORE_PASSWORD")
            val alias = System.getenv("WCA_APK_KEY_ALIAS")
            val keyPass = System.getenv("WCA_APK_KEY_PASSWORD")
            if (!path.isNullOrBlank()) {
                require(!storePass.isNullOrBlank() && !alias.isNullOrBlank() && !keyPass.isNullOrBlank()) {
                    "Credenciais de assinatura WCA incompletas."
                }
                storeFile = file(path)
                storePassword = storePass
                keyAlias = alias
                keyPassword = keyPass
            }
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.getByName("wcaRelease") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

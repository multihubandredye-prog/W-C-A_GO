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
        versionCode = 2
        versionName = "1.0-dev2"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

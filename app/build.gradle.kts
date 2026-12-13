plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.alami.flagbar"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.alami.flagbar"
        minSdk = 26
        targetSdk = 34
        versionCode = 11
        versionName = "0.9.1-test"
    }

    signingConfigs {
        getByName("debug") {
            // Fixed test key so each new test build installs over the previous one.
            storeFile = file("test-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

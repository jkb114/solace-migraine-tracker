import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "uk.solace.tracker"
    compileSdk = 36

    defaultConfig {
        applicationId = "uk.solace.tracker"
        minSdk = 26
        targetSdk = 36
        versionCode = 335
        versionName = "0.2.0"
    }

    signingConfigs {
        create("release") {
            val propsFile = rootProject.file("keystore.properties")
            val props = Properties().apply {
                if (propsFile.exists()) propsFile.inputStream().use { load(it) }
            }
            val storePath = props.getProperty("storeFile")
                ?: System.getenv("SOLACE_KEYSTORE_PATH")
                ?: "../keystore/solace-release.jks"
            storeFile = file(storePath)
            storePassword = props.getProperty("storePassword") ?: System.getenv("SOLACE_KEYSTORE_PASS") ?: ""
            keyAlias = props.getProperty("keyAlias") ?: System.getenv("SOLACE_KEY_ALIAS") ?: ""
            keyPassword = props.getProperty("keyPassword") ?: System.getenv("SOLACE_KEY_PASS") ?: ""
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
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

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.webkit:webkit:1.11.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.health.connect:connect-client:1.1.0-alpha07")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}

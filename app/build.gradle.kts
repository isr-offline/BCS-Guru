import java.util.Properties
import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Load keystore properties from project root (gitignored — keep secret!)
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProps = Properties()
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.reader().use { keystoreProps.load(it) }
}

android {
    namespace = "isr.offlineproject.bcsguru"
    compileSdk {
        // Android 17 — API 37.1 platform (minor 1; extension levels not
        // installed separately on this machine, so no sdkExtension here).
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "isr.offlineproject.bcsguru"
        minSdk = 24
        targetSdk = 37
        versionCode = 6
        versionName = "1.0.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"


    }

    // AGP 9.x: localeFilters replaces deprecated resourceConfigurations
    androidResources {
        localeFilters.addAll(listOf("bn", "en"))
        // Store the sherpa-onnx TTS model and pre-compressed .db.gz without double-compression.
        noCompress += listOf("onnx", "gz")
    }

    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
        create("release") {
            storeFile = file(keystoreProps.getProperty("storeFile", "bcsguru-release.keystore"))
            storePassword = keystoreProps.getProperty("storePassword", "")
            keyAlias = keystoreProps.getProperty("keyAlias", "bcsguru")
            keyPassword = keystoreProps.getProperty("keyPassword", "")
            // V1 (JAR signing) disabled — V2+ is more secure and sufficient for minSdk 24
            enableV1Signing = false
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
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
    kotlin {
        jvmToolchain(11)
    }
    buildFeatures {
        compose = true
    }
    packaging {
        jniLibs {
            keepDebugSymbols.add("**/*.so")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation("com.google.code.gson:gson:2.10.1")
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.work.runtime.ktx)
    implementation("androidx.startup:startup-runtime:1.2.0")
    implementation(libs.zxing.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // LaTeX/Math rendering for complex mathematical expressions
    implementation("io.github.huarangmeng:latex-base:1.0.3")
    implementation("io.github.huarangmeng:latex-parser:1.0.3")
    implementation("io.github.huarangmeng:latex-renderer:1.0.3")

    testImplementation(libs.junit)
    // Real org.json for JVM unit tests (the android.jar stub throws "Stub!");
    // lets tests parse the shipped asset JSON through MathShortcutStore.
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Compose BOM 2024.12.01 manages these versions — no need for manual force
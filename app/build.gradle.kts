plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.krishnalatwal.parkease"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.krishnalatwal.parkease"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    // Downloadable Google Fonts (Space Grotesk + Inter), BOM-managed version.
    implementation(libs.androidx.compose.ui.text.google.fonts)
    // Glassmorphism blur (Haze 1.2.1: hazeSource / hazeEffect API).
    implementation(libs.haze)
    // Hand-authored Lottie animations in assets/lottie (no network, no account).
    implementation(libs.lottie.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)
    // OpenStreetMap — free, no API key / billing account (unlike Google Maps SDK).
    implementation(libs.osmdroid.android)
    // QR generation for booking tickets, fully offline.
    implementation(libs.zxing.core)
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)
}

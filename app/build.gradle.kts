plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias (libs.plugins.serialization)
}

android {
    namespace = "com.example.voxo"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.voxo"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    }
    buildFeatures {
        compose = true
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
    implementation("com.google.accompanist:accompanist-permissions:0.34.0")
    // Client Ktor pour les WebSockets
    implementation("io.ktor:ktor-client-core:2.3.11")
    implementation("io.ktor:ktor-client-okhttp:2.3.11")
    implementation("io.ktor:ktor-client-websockets:2.3.11")
    //concentus implementation de OPUS
    //implementation("com.gstreamer-java:concentus:1.0.0")
   implementation("io.github.jaredmdobson:concentus:1.0.2")
    // WebRTC Android SDK moderne (recommandé en 2026)
    implementation("io.getstream:stream-webrtc-android:1.3.10")
    // Client Ktor et son moteur Android
    implementation("io.ktor:ktor-client-android:2.3.11")
    // Pour la gestion automatique du JSON
    implementation("io.ktor:ktor-client-content-negotiation:2.3.11")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.11")
    //implementation(libs.androidx.compose.remote.creation.compose)
    implementation("androidx.compose.material:material-icons-extended")
    //viewmodel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    //navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation(libs.androidx.material3)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
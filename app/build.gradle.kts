plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("com.google.gms.google-services")
}

android {
    namespace = "edu.ap.savebite"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "edu.ap.savebite"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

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
    androidResources {
        // The languages of the values folders, for the language setting of the phone
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    // await() on Firebase Tasks
    implementation(libs.kotlinx.coroutines.play.services)
    // collectAsStateWithLifecycle (lab OSM)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Map (lab OSM)
    implementation(libs.osmdroid.android)
    // Nominatim reverse geocoding (lab OSM)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    // Local database (lab Room)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // Camera permission (lab Permissions)
    implementation(libs.accompanist.permissions)
    // Current location of the device (FusedLocationProviderClient)
    implementation(libs.play.services.location)
    // Make and scan the QR code of a pickup code (ADR 0007)
    implementation(libs.zxing.android.embedded)
    // Theme of the app (lab DataStore)
    implementation(libs.androidx.datastore.preferences)
    // Language of the app, also before Android 13
    implementation(libs.androidx.appcompat)
}

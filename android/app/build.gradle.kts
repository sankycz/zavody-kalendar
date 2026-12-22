plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "cz.zavodyaut.app"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        // Same id as the iOS app (ios/, Bundle ID cz.zavodyaut.app). Can't change once released.
        applicationId = "cz.zavodyaut.app"
        minSdk = 26
        targetSdk = 36
        // versionCode must grow with every release (APK from the web and later Google Play).
        versionCode = 14
        versionName = "1.3"
    }

    // Release signing: the key and its password are NOT in the repository.
    // scripts/android-release.sh passes them in environment variables (docs/ANDROID.md).
    // Without them the release build stays unsigned.
    signingConfigs {
        create("release") {
            val path = System.getenv("ZA_KEYSTORE_PATH")
            if (path != null) {
                storeFile = file(path)
                storePassword = System.getenv("ZA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ZA_KEY_ALIAS") ?: "zavodyaut"
                keyPassword = System.getenv("ZA_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (System.getenv("ZA_KEYSTORE_PATH") != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // The web APK is one universal file: only ARM phones (MapLibre ships native libs
            // for every ABI, x86 is just emulators). Debug keeps all ABIs for the emulator.
            ndk { abiFilters += setOf("arm64-v8a", "armeabi-v7a") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}


dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.splashscreen)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.maplibre)
    implementation(libs.play.review)
    testImplementation(libs.junit)
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.assetguard.app"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.assetguard.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "1.0-phase6"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Optional fixed debug keystore (CI only): when DEBUG_KEYSTORE_PATH is
    // present (set by android-ci.yml from GitHub Secrets), sign debug builds
    // with it so QA installs share one signature. Without the env var this
    // block is skipped and the standard default debug keystore is used.
    // See docs/CI_AND_RELEASE.md. Never commit a real keystore.
    signingConfigs {
        val ciDebugKeystorePath = System.getenv("DEBUG_KEYSTORE_PATH")
            ?.takeIf { it.isNotBlank() }
        if (ciDebugKeystorePath != null) {
            getByName("debug") {
                storeFile = file(ciDebugKeystorePath)
                storePassword = System.getenv("DEBUG_KEYSTORE_PASSWORD")
                    ?.takeIf { it.isNotBlank() } ?: "android"
                keyAlias = System.getenv("DEBUG_KEY_ALIAS")
                    ?.takeIf { it.isNotBlank() } ?: "androiddebugkey"
                keyPassword = System.getenv("DEBUG_KEY_PASSWORD")
                    ?.takeIf { it.isNotBlank() } ?: "android"
            }
        }
    }

    buildTypes {
        release {
            // Phase 5 release hardening: R8 minification + resource shrinking.
            // Rules live in proguard-rules.pro (Room, ML Kit, CameraX,
            // WorkManager are reflection/JNI heavy). The release build is
            // left unsigned in the repo — Play App Signing signs the
            // uploaded AAB with the upload key (docs/PLAY_STORE_CHECKLIST.md).
            isMinifyEnabled = true
            isShrinkResources = true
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Phase 4: daily offline warranty reminder check (non-exact, no alarms).
    implementation(libs.androidx.work.runtime.ktx)

    // Phase 3: bundled, offline camera and ML Kit features.
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.sqlite.framework)
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.kreativekoala.lullabyhaven"
    compileSdk = 36

    signingConfigs {
        create("release") {
            // Credentials live outside the repo, in ~/.gradle/gradle.properties:
            // ANDROID_UPLOAD_STORE_FILE, ANDROID_UPLOAD_STORE_PASSWORD, ANDROID_UPLOAD_KEY_ALIAS, ANDROID_UPLOAD_KEY_PASSWORD
            val uploadStore = providers.gradleProperty("ANDROID_UPLOAD_STORE_FILE").orNull
            if (uploadStore != null) {
                storeFile = file(uploadStore)
                storePassword = providers.gradleProperty("ANDROID_UPLOAD_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("ANDROID_UPLOAD_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("ANDROID_UPLOAD_KEY_PASSWORD").get()
            } else if (gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }) {
                throw GradleException("Release signing needs ANDROID_UPLOAD_* in ~/.gradle/gradle.properties (see build.gradle.kts).")
            }
        }
    }

    defaultConfig {
        applicationId = "com.kreativekoala.lullabyhaven"
        minSdk = 26
        targetSdk = 36
        versionCode = 28
        versionName = "1.2.23"
        // Check-in questions (feedback/ExitFeedback.kt): the per-app key for the lifecycle server. Blank = nothing is sent.
        // Release: ORG_GRADLE_PROJECT_exitFeedbackKey="$(security find-generic-password -s LIFECYCLE_KEY_LULLABYHAVEN -a app-lifecycle -w)"
        buildConfigField("String", "EXIT_FEEDBACK_KEY", "\"${(project.findProperty("exitFeedbackKey") as String?) ?: ""}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // TODO: wire real backend base URL(s) once credentials/infra are confirmed for Android.
        // iOS talks to https://listenai-backend.fly.dev for cloned-voice + story-generation +
        // TTS job endpoints (this is the SAME backend that powers Audexa/ReadAloud voice
        // cloning + Kokoro TTS on the shared Hetzner box) -- do not point this at a new backend.
        buildConfigField("String", "API_BASE_URL", "\"https://listenai-backend.fly.dev\"")
        // Local daily narration limit (data/NarrationQuota.kt): false = count and log only, true = refuse. The gateway's own refusals are always honoured.
        buildConfigField("boolean", "NARRATION_QUOTA_ENFORCE", "false")
    }

    buildTypes {
        debug {
            isDebuggable = true
            // Phone tests: -PAPP_ID_SUFFIX=.prtest installs next to the store app instead of over it.
            providers.gradleProperty("APP_ID_SUFFIX").orNull?.let { applicationIdSuffix = it }
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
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

    // lifecycle 2.9 (pulled in by navigation-compose 2.9.8) ships a NullSafeMutableLiveData detector that crashes AGP 8.7's
    // lint (IncompatibleClassChangeError on KaCallableMemberCall). The app has no MutableLiveData, so the check finds nothing.
    lint {
        disable += "NullSafeMutableLiveData"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        // Screenshot tests (ui/ScreenshotTest.kt) render the screens on the JVM with Robolectric and need R.string.*
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // Keep every language in the bundle so the in-app language picker (and the Android 13+ per-app language setting) can
    // switch to a language other than the phone's languages without falling back to English. With language splits on,
    // Play delivers only the phone's languages.
    bundle {
        language {
            enableSplit = false
        }
    }
}

dependencies {
    // UserSignalKit: the check-in questions (feedback/ExitFeedback.kt)
    implementation(project(":usersignal"))
    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // DataStore
    implementation(libs.datastore.preferences)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Media3 / ExoPlayer (bedtime story + sound playback)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.session)

    // Image Loading
    implementation(libs.coil.compose)

    // Accompanist (mic permission handling)
    implementation(libs.accompanist.permissions)

    // PaywallKit (shared subscription/paywall UI across the portfolio)
    implementation(project(":paywallkit"))

    // RatingKit (Play In-App Review wrapper, matches iOS review-prompt behavior)
    implementation(project(":ratingkit"))
    implementation(project(":enjoy"))
    implementation(project(":notices")) // fix notices: "we're fixing a problem you ran into" card (off until the Worker serves notices)
    implementation(project(":whatsnew"))
    implementation(project(":update"))

    // Testing
    testImplementation("junit:junit:4.13.2")
    // Screenshot tests on the JVM (no phone): Robolectric native graphics + Compose test rule
    testImplementation("org.robolectric:robolectric:4.15.1")
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// A release bundle without the exit-feedback key would ship the questions switched off: refuse to build it.
val exitFeedbackKeyForRelease = (project.findProperty("exitFeedbackKey") as String?).orEmpty()
tasks.matching { it.name == "bundleRelease" }.configureEach {
    doFirst {
        if (exitFeedbackKeyForRelease.isBlank()) throw GradleException("exitFeedbackKey is not set (Keychain LIFECYCLE_KEY_LULLABYHAVEN, account app-lifecycle)")
    }
}

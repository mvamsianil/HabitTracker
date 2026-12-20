plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.habittracker.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.habittracker.app"
        minSdk = 29          // Android 10+
        targetSdk = 34
        versionCode = 4
        versionName = "2.2.0"
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    applicationVariants.all(Action {
        val variant = this
        variant.outputs.toList().forEach { output ->
            (output as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName = "HabitTracker-v${variant.versionName}.apk"
        }
    })
}
// No AndroidX dependencies: plain framework APIs only, so the APK stays tiny.

plugins {
    alias(libs.plugins.android.application)
}

// Firebase reads app/google-services.json, which is kept out of git and shared privately.
// Without it the app still builds and runs; push notifications are then simply off and the
// in-app notifications list is used instead.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.example.campusfix"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.campusfix"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        val baseUrl = (project.findProperty("campusfix.baseUrl") as String?)
            ?: "http://10.0.2.2:8080/"
        buildConfigField("String", "BASE_URL", "\"$baseUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            // R8 optimization is off. With it on, the release APK crashed at start-up with
            // an IllegalAccessError in the renamed Firebase and Kotlin classes.
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    annotationProcessor(libs.room.compiler)
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.converter.gson)
    implementation(libs.glide)
    implementation(libs.firebase.messaging)
    implementation(libs.logging.interceptor)
    implementation(libs.material)
    implementation(libs.retrofit)
    implementation(libs.room.runtime)
    implementation(platform(libs.firebase.bom))
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
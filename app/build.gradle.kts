plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.tionlite.controller"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "app.tionlite.controller"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }
}

dependencyLocking {
    lockAllConfigurations()
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    constraints {
        // Keep the Android lint tool's transitive dependencies on patched releases.
        add("androidLintTool", "com.google.guava:guava:33.7.2-android") {
            version { strictly("33.7.2-android") }
        }
        add("androidLintTool", "org.apache.commons:commons-lang3:3.18.0") {
            version { strictly("3.18.0") }
        }
        add("androidLintTool", "org.apache.httpcomponents:httpclient:4.5.13") {
            version { strictly("4.5.13") }
        }
        add("androidLintTool", "org.bouncycastle:bcpkix-jdk18on:1.84") {
            version { strictly("1.84") }
        }
        add("androidLintTool", "org.bouncycastle:bcprov-jdk18on:1.85") {
            version { strictly("1.85") }
        }
    }
}

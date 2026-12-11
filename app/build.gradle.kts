import app.tionlite.gradle.VersionCalculator

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
    version.set(libs.versions.ktlint.get())
}

detekt {
    toolVersion = libs.versions.detekt.get()
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    source.setFrom(
        files(
            "src/main/java",
            "src/test/java",
            "src/androidTest/java",
        ),
    )
}

// Retained as the compatibility baseline until a numeric Git version tag is added.
val appVersionSeed = "0.1.0"
val appVersionTargetSha =
    providers.gradleProperty("appVersionTargetSha").orNull
        ?: providers.environmentVariable("APP_VERSION_TARGET_SHA").orNull
        ?: "HEAD"
val appPrSourceSha =
    providers.gradleProperty("appPrSourceSha").orNull
        ?: providers.environmentVariable("APP_PR_SOURCE_SHA").orNull
val appVersionName =
    VersionCalculator.buildVersion(
        rootDir,
        appVersionTargetSha,
        appVersionSeed,
        appPrSourceSha,
    )

val releaseStorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
val releaseStorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
val releaseSigningValues =
    listOf(
        releaseStorePath,
        releaseStorePassword,
        releaseKeyAlias,
        releaseKeyPassword,
    )
val hasReleaseSigning = releaseSigningValues.all { !it.isNullOrBlank() }
require(hasReleaseSigning || releaseSigningValues.all { it.isNullOrBlank() }) {
    "Set all four ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, and ANDROID_KEY_PASSWORD environment variables to sign a release APK."
}

android {
    namespace = "app.tionlite.controller"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }

    defaultConfig {
        applicationId = "app.tionlite.controller"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(requireNotNull(releaseStorePath))
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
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

tasks.register("printAppVersionName") {
    group = "help"
    description = "Prints the calculated app version name."
    doLast {
        println("APP_VERSION_NAME=${android.defaultConfig.versionName}")
    }
}

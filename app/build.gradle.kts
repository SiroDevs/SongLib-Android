import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.songlib.hilt)
    alias(libs.plugins.devtools.ksp)
    alias(libs.plugins.kotlin.serialization)
    id("kotlin-parcelize")
    alias(libs.plugins.io.sentry)
    alias(libs.plugins.google.services)
}

val keystoreProperties = Properties()
val keystorePropertiesFile = listOf(
    rootProject.file("keystore/key.properties"),
    project.file("keystore/key.properties"),
).firstOrNull { it.exists() }
if (keystorePropertiesFile?.exists() == true) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

val releaseKeyAlias = keystoreProperties.getProperty("KEY_ALIAS")
    ?: keystoreProperties.getProperty("keyAlias")
val releaseKeyPassword = keystoreProperties.getProperty("KEY_PASSWORD")
    ?: keystoreProperties.getProperty("keyPassword")
val releaseStorePassword = keystoreProperties.getProperty("KEYSTORE_PASSWORD")
    ?: keystoreProperties.getProperty("storePassword")
val releaseStorePath = keystoreProperties.getProperty("STORE_FILE")
    ?: keystoreProperties.getProperty("storeFile")
val configuredReleaseStore = releaseStorePath?.let { file(it) }?.takeIf { it.isFile }
val adjacentReleaseStore = keystorePropertiesFile?.parentFile
    ?.resolve("release.jks")?.takeIf { it.isFile }
val releaseStoreFile = configuredReleaseStore ?: adjacentReleaseStore
val releaseSigningConfigured = !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() && !releaseStorePassword.isNullOrBlank() &&
    releaseStoreFile != null

val localProperties = Properties()
val localPropertiesFile = project.rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

android {
    compileSdk = 37

    defaultConfig {
        applicationId = "com.songlib"
        versionCode = 880
        versionName = "1.0.880"
        minSdk = 26
        targetSdk = 37

        multiDexEnabled = true
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("release") {
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
                storePassword = requireNotNull(releaseStorePassword)
                storeFile = requireNotNull(releaseStoreFile)
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            isDebuggable = true
        }
        getByName("release") {
            isMinifyEnabled = true
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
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
        buildConfig = true
    }

    lint {
        disable += "NullSafeMutableLiveData"
    }

    namespace = "com.songlib"
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    // Core modules
    implementation(project(":core:casting"))
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":core:design_system"))
    implementation(project(":core:network"))
    implementation(project(":core:ui"))

    // Feature modules
    implementation(project(":feature:account"))
    implementation(project(":feature:casting"))
    implementation(project(":feature:selection"))
    implementation(project(":feature:home"))
    implementation(project(":feature:history"))
    implementation(project(":feature:drafts"))
    implementation(project(":feature:edits"))
    implementation(project(":feature:listing"))
    implementation(project(":feature:song"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:help"))
    implementation(project(":feature:how_it_works"))
    implementation(project(":feature:donation"))

    // Navigation
    implementation(libs.compose.navigation)
    implementation(libs.compose.hilt.navigation)

    // Activity
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.concurrent.futures)

    // WorkManager
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Google Sign-In (Credential Manager)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)

    // Firebase Auth
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.test.manifest)
}

sentry {
    debug.set(true)
    org.set("futuristicken")
    projectName.set("songlib-android")
    includeSourceContext.set(true)
    authToken.set(localProperties.getProperty("SENTRY_AUTH_TOKEN"))
}

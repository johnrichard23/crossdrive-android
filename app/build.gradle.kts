import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

fun loadEnvConfig(name: String): Properties =
    Properties().apply {
        rootProject.file("config/$name.properties").inputStream().use(::load)
    }

val debugEnv = loadEnvConfig("debug")
val stagingEnv = loadEnvConfig("staging")
val releaseEnv = loadEnvConfig("release")

android {
    namespace = "com.crossdrivemissions.crossdrive"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 0
            }
    }

    defaultConfig {
        applicationId = "com.crossdrivemissions.crossdrive"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_display_name", debugEnv.getProperty("APP_DISPLAY_NAME"))
            buildConfigField("String", "BUILD_FLAVOR", "\"debug\"")
            buildConfigField("String", "API_BASE_URL", "\"${debugEnv.getProperty("API_BASE_URL")}\"")
            buildConfigField("String", "DEEP_LINK_SCHEME", "\"${debugEnv.getProperty("DEEP_LINK_SCHEME")}\"")
            buildConfigField(
                "String",
                "GOOGLE_SERVER_CLIENT_ID",
                "\"${debugEnv.getProperty("GOOGLE_SERVER_CLIENT_ID", "")}\"",
            )
            resValue("string", "facebook_app_id", debugEnv.getProperty("FACEBOOK_APP_ID", ""))
            resValue("string", "facebook_client_token", debugEnv.getProperty("FACEBOOK_CLIENT_TOKEN", ""))
        }
        create("staging") {
            initWith(getByName("release"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            matchingFallbacks += listOf("release")
            signingConfig = signingConfigs.getByName("debug")
            resValue("string", "app_display_name", stagingEnv.getProperty("APP_DISPLAY_NAME"))
            buildConfigField("String", "BUILD_FLAVOR", "\"staging\"")
            buildConfigField("String", "API_BASE_URL", "\"${stagingEnv.getProperty("API_BASE_URL")}\"")
            buildConfigField("String", "DEEP_LINK_SCHEME", "\"${stagingEnv.getProperty("DEEP_LINK_SCHEME")}\"")
            buildConfigField(
                "String",
                "GOOGLE_SERVER_CLIENT_ID",
                "\"${stagingEnv.getProperty("GOOGLE_SERVER_CLIENT_ID", "")}\"",
            )
            resValue("string", "facebook_app_id", stagingEnv.getProperty("FACEBOOK_APP_ID", ""))
            resValue("string", "facebook_client_token", stagingEnv.getProperty("FACEBOOK_CLIENT_TOKEN", ""))
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            resValue("string", "app_display_name", releaseEnv.getProperty("APP_DISPLAY_NAME"))
            buildConfigField("String", "BUILD_FLAVOR", "\"release\"")
            buildConfigField("String", "API_BASE_URL", "\"${releaseEnv.getProperty("API_BASE_URL")}\"")
            buildConfigField("String", "DEEP_LINK_SCHEME", "\"${releaseEnv.getProperty("DEEP_LINK_SCHEME")}\"")
            buildConfigField(
                "String",
                "GOOGLE_SERVER_CLIENT_ID",
                "\"${releaseEnv.getProperty("GOOGLE_SERVER_CLIENT_ID", "")}\"",
            )
            resValue("string", "facebook_app_id", releaseEnv.getProperty("FACEBOOK_APP_ID", ""))
            resValue("string", "facebook_client_token", releaseEnv.getProperty("FACEBOOK_CLIENT_TOKEN", ""))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
        aidl = false
        shaders = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    jvmTarget = "17"
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.browser)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.facebook.login)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
}

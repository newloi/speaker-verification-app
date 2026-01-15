import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    id("com.google.dagger.hilt.android")
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(FileInputStream(localPropertiesFile))
}

android {
    namespace = "com.example.speakerverification"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.speakerverification"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val brokerUrl = localProperties.getProperty("BROKER_URL")
        buildConfigField("String", "BROKER_URL", "\"${brokerUrl}\"")
        val brokerUsername = localProperties.getProperty("BROKER_USERNAME")
        buildConfigField("String", "BROKER_USERNAME", "\"${brokerUsername}\"")
        val brokerPassword = localProperties.getProperty("BROKER_PASSWORD")
        buildConfigField("String", "BROKER_PASSWORD", "\"${brokerPassword}\"")
        val getApiKey = localProperties.getProperty("GET_API_KEY")
        buildConfigField("String", "GET_API_KEY", "\"${getApiKey}\"")
        val postApiKey = localProperties.getProperty("POST_API_KEY")
        buildConfigField("String", "POST_API_KEY", "\"${postApiKey}\"")
        val putApiKey = localProperties.getProperty("PUT_API_KEY")
        buildConfigField("String", "PUT_API_KEY", "\"${putApiKey}\"")
        val deleteApiKey = localProperties.getProperty("DELETE_API_KEY")
        buildConfigField("String", "DELETE_API_KEY", "\"${deleteApiKey}\"")
        val apiUrl = localProperties.getProperty("API_URL")
        buildConfigField("String", "API_URL", "\"${apiUrl}\"")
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

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.gson)

    implementation(libs.hilt.android)
    annotationProcessor(libs.hilt.compiler)

    implementation(libs.material.v1120)

    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    implementation(libs.lottie)

    implementation(libs.pytorch.android.lite)

    implementation(libs.retrofit)
    implementation(libs.converter.gson)

    implementation(libs.org.eclipse.paho.client.mqttv3)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
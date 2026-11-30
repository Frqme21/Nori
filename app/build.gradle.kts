import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystoreProperties = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

private fun Properties.required(key: String): String =
    getProperty(key) ?: error("Missing $key in keystore.properties")

android {
    namespace = "frqme.isa.nori"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "frqme.isa.nori"
        minSdk = 35
        targetSdk = 37
        versionCode = 28
        versionName = "1.0.7"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release")
        getByName("release") {
            storeFile = rootProject.file(keystoreProperties.required("storeFile"))
            storePassword = keystoreProperties.required("storePassword")
            keyAlias = keystoreProperties.required("keyAlias")
            keyPassword = keystoreProperties.required("keyPassword")
        }
    }

    buildTypes {
        debug {
            // Keep local builds instant; R8 is only for the release artifact.
            isMinifyEnabled = false
        }
        release {
            // R8 breaks ML Kit subject segmentation's internal Dagger wiring,
            // so the release build stays unminified until that is fixed upstream.
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // The icons artifacts carry Kotlin Multiplatform metadata; the common
    // stdlib stub inside them is not published for this toolchain.
    configurations.configureEach {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-common")
    }

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    // Icons ship as Kotlin Multiplatform metadata; the common stdlib stub is
    // only for non-Android targets and is not published for this toolchain.
    implementation(libs.androidx.compose.material.icons.extended) {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-common")
    }
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.material.color.utilities)
    implementation(libs.haze)
    // On-device subject segmentation for locally generated depth wallpapers.
    implementation("com.google.android.gms:play-services-mlkit-subject-segmentation:16.0.0-beta1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

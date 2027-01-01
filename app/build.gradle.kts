plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties: Map<String, String> = if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.readLines(Charsets.UTF_8)
        .mapNotNull { rawLine ->
            val trimmed = rawLine.trimStart()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) {
                null
            } else {
                val idx = rawLine.indexOf('=')
                if (idx > 0) {
                    rawLine.substring(0, idx).trim() to rawLine.substring(idx + 1)
                } else {
                    null
                }
            }
        }
        .toMap()
} else {
    emptyMap()
}

val hasReleaseSigning =
    keystorePropertiesFile.exists() &&
        listOf("storeFile", "storePassword", "keyAlias", "keyPassword").all { key ->
            !keystoreProperties[key].isNullOrBlank()
        }

val baseVersionCode = 10001
val baseVersionName = "1.0.1"
val screenshotsVersionName =
    (project.findProperty("screenshotsVersionName") as String?)?.trim()?.takeIf { it.isNotEmpty() }
val screenshotsVersionCode =
    (project.findProperty("screenshotsVersionCode") as String?)?.trim()?.toIntOrNull()
if ((screenshotsVersionName != null || screenshotsVersionCode != null) &&
    gradle.startParameter.taskNames.any {
        it.contains("Release", ignoreCase = true) || it.contains("Debug", ignoreCase = true)
    }
) {
    throw GradleException(
        "screenshotsVersionName/screenshotsVersionCode solo pueden usarse con tareas Screenshots."
    )
}

android {
    namespace = "dev.velkipo.bezeltv.helper"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.velkipo.bezeltv.helper"
        minSdk = 24
        targetSdk = 35
        versionCode = screenshotsVersionCode ?: baseVersionCode
        versionName = screenshotsVersionName ?: baseVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        // Automatically generate locales_config.xml for Android 13+ per-app languages (Weblate ready).
        generateLocaleConfig = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getValue("storeFile"))
                storePassword = keystoreProperties.getValue("storePassword")
                keyAlias = keystoreProperties.getValue("keyAlias")
                keyPassword = keystoreProperties.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        create("screenshots") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".screenshots"
            versionNameSuffix = ""
            matchingFallbacks += listOf("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    // Required for F-Droid / Reproducible Builds: omit Google-encrypted dependency metadata block in APKs,
    // while preserving it in Google Play App Bundles (.aab).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.tv.material)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

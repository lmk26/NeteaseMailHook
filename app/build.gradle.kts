import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.lmk26.neteasemailhook"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.lmk26.neteasemailhook"
        minSdk = 27
        targetSdk = 37
        versionCode = 100
        versionName = "1.0.0"
    }

    val commonStoreFile = providers.gradleProperty("common.signing.storeFile").orNull
    val commonStorePassword = providers.gradleProperty("common.signing.storePassword").orNull
    val commonKeyAlias = providers.gradleProperty("common.signing.keyAlias").orNull
    val commonKeyPassword = providers.gradleProperty("common.signing.keyPassword").orNull
    val hasCommonSigning = !commonStoreFile.isNullOrBlank() &&
        !commonStorePassword.isNullOrBlank() &&
        !commonKeyAlias.isNullOrBlank() &&
        !commonKeyPassword.isNullOrBlank()

    if (hasCommonSigning) {
        signingConfigs {
            create("common") {
                storeFile = file(commonStoreFile)
                storePassword = commonStorePassword
                keyAlias = commonKeyAlias
                keyPassword = commonKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (hasCommonSigning) {
                signingConfig = signingConfigs.getByName("common")
            }
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasCommonSigning) {
                signingConfigs.getByName("common")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
    compileOnly("de.robv.android.xposed:api:82")
}

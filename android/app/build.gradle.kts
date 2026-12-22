plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val debugKeystore = file(System.getProperty("user.home") + "/.android/debug.keystore")

android {
    namespace = "com.argentum.tuner"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.argentum.tuner"
        // Android 7.0+ — requisito efectivo de Shizuku API 13.1.5.
        minSdk = 24
        targetSdk = 34
        versionCode = 1002
        versionName = "1.2"
    }

    signingConfigs {
        // Firma con la clave debug para que el release sea INSTALABLE por cualquiera
        create("releaseAdHoc") {
            storeFile = debugKeystore
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            // Release completo: conserva interfaz, overlays y rutas de reflexión de Shizuku.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Firma ad-hoc con debug keystore si existe; si no, usa la debug nativa.
            signingConfig = if (debugKeystore.exists()) {
                signingConfigs.getByName("releaseAdHoc")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            // Instalable directo por ADB o archivo
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Sin AndroidX, sin Material, sin dependencias externas.
    // Solo android.* framework → sincroniza y compila casi en cualquier entorno.
    dependencies {
        implementation("dev.rikka.shizuku:api:13.1.5")
        implementation("dev.rikka.shizuku:provider:13.1.5")
    }
}

kotlin {
    jvmToolchain(17)
}

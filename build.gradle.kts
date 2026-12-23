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
        minSdk = 23          // Android 6.0 en adelante (requisito de Shizuku)
        targetSdk = 34
        versionCode = 1006
        versionName = "2.3"
        // Solo las ABIs reales de teléfonos: APK más pequeño
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    signingConfigs {
        create("releaseAdHoc") {
            storeFile = debugKeystore
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            // Ofuscación R8: el código propio queda renombrado; las librerías
            // de terceros (ADB, Conscrypt, Shizuku) se protegen en proguard-rules.pro
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (debugKeystore.exists()) {
                signingConfigs.getByName("releaseAdHoc")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs { useLegacyPackaging = true }
        resources {
            excludes += setOf(
                "META-INF/*.version", "META-INF/LICENSE*", "META-INF/DEPENDENCIES",
                "META-INF/AL2.0", "META-INF/LGPL2.1", "META-INF/NOTICE*",
            )
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // Emparejamiento por código + conexión ADB local (depuración inalámbrica)
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("com.github.MuntashirAkon:sun-security-android:1.1")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    // Shizuku (puente de shell sin root)
    implementation("dev.rikka.shizuku:api:12.2.0")
    implementation("dev.rikka.shizuku:provider:12.2.0")
}

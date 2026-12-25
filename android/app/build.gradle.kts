plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Owner-provided public base URL only. Never read any provider API key during Android builds.
val hugoOrigin = providers.environmentVariable("HUGO_PUBLIC_ORIGIN").orNull.orEmpty().trim().trimEnd('/')
require(hugoOrigin.isBlank() || hugoOrigin.matches(Regex("https://[a-zA-Z0-9.-]+"))) { "HUGO_PUBLIC_ORIGIN debe ser un origen HTTPS sin ruta" }

android {
    buildFeatures { buildConfig = true }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "750m"
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2/")
            }
        }
    }
    namespace = "com.argentum.tuner"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.argentum.tuner"
        minSdk = 23          // Android 6.0 en adelante (requisito de Shizuku)
        targetSdk = 34
        versionCode = 1010
        versionName = "1.4"
        buildConfigField("String", "HUGO_ORIGIN", "\"$hugoOrigin\"")
        // Solo las ABIs reales de teléfonos: APK más pequeño
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".lab"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "ARGENTUM Lab")
        }
        release {
            resValue("string", "app_name", "ARGENTUM")
            // La firma de publicación se hace fuera del proyecto.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("lab") {
            initWith(getByName("release"))
            applicationIdSuffix = ".lab"
            resValue("string", "app_name", "ARGENTUM 1.4")
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            matchingFallbacks += listOf("release")
        }
    }
    sourceSets.getByName("lab").res.srcDir("src/debug/res")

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

// Robolectric supplies conscrypt-openjdk-uber. The Android JNI AAR is only for the device.
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "org.conscrypt", module = "conscrypt-android")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("org.json:json:20240303")
    implementation("androidx.webkit:webkit:1.11.0")
    // Emparejamiento por código + conexión ADB local (depuración inalámbrica)
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("com.github.MuntashirAkon:sun-security-android:1.1")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    // Shizuku (puente de shell sin root)
    implementation("dev.rikka.shizuku:api:12.2.0")
    implementation("dev.rikka.shizuku:provider:12.2.0")
}

// ARGENTUM · Sistema de módulos
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2")
            content { includeModule("org.robolectric", "nativeruntime-dist-compat") }
        }
        mavenCentral()
        maven { url = uri("https://jitpack.io") }   // libadb-android (emparejamiento inalámbrico)
    }
}
rootProject.name = "Argentum"
include(":app")

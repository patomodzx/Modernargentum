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
        mavenCentral()
        maven { url = uri("https://jitpack.io") }   // libadb-android (emparejamiento inalámbrico)
    }
}
rootProject.name = "Argentum"
include(":app")

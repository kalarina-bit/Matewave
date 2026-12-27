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
        // The Alata library is published from its GitHub repository
        maven("https://jitpack.io") {
            content { includeModule("com.github.kalarina-bit", "alata-android") }
        }
    }
}

rootProject.name = "Matewave"
include(":app")

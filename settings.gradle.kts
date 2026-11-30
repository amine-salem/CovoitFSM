// Where Gradle looks for PLUGINS (the Android Gradle Plugin itself).
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

// Where Gradle looks for LIBRARIES (appcompat, material, later Firebase).
// FAIL_ON_PROJECT_REPOS forbids modules from declaring their own repositories,
// so there is exactly one place that controls where code comes from.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "CovoitFSM"
include(":app")

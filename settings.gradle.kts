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
    }
}

rootProject.name = "VNotes"

include(
    ":app",
    ":core:common",
    ":core:data",
    ":core:ui",
    ":feature:notes",
    ":feature:editor",
    ":feature:settings",
)

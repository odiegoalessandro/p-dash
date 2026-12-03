pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PDash"
include(":app")
include(":core:authentication")
include(":core:calendar")
include(":core:common")
include(":core:database")
include(":core:designsystem")
include(":core:model")
include(":core:network")
include(":core:notifications")
include(":core:news")
include(":core:synchronization")
include(":core:tasks")
include(":core:weather")
include(":core:youtube")
include(":feature:calendar")
include(":feature:dashboard")
include(":feature:news")
include(":feature:settings")
include(":feature:tasks")
include(":feature:weather")
include(":feature:youtube")
include(":widget")

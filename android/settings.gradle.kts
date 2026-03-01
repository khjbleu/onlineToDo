pluginManagement {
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

rootProject.name = "OnlineToDo"

include(":app")
include(":core:model")
include(":core:data")
include(":core:database")
include(":core:network")
include(":core:common")
include(":feature:auth")
include(":feature:home")
include(":feature:tododetail")
include(":feature:calendar")
include(":feature:team")
include(":feature:settings")
include(":widget")

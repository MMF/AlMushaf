pluginManagement {
    includeBuild("build-logic")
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

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "AlMushaf"

include(":app")
include(":core:model")
include(":core:designsystem")
include(":core:database")
include(":core:datastore")
include(":core:data")
include(":core:mushaf")
include(":core:audio")
include(":core:reminders")
include(":feature:onboarding")
include(":feature:home")
include(":feature:reader")
include(":feature:index")
include(":feature:settings")
include(":feature:audio")
include(":feature:search")
include(":feature:tafsir")
include(":feature:wordtools")
include(":feature:khatmah")
include(":feature:memorize")
include(":feature:reminders")
include(":feature:tajweed")
include(":feature:plans")
include(":feature:stats")

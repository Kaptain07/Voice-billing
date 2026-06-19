// Root Gradle settings — VoiceGST AI multi-module Android app (implementguide.md §3)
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

rootProject.name = "VoiceGST"

include(":app")
include(":core:designsystem")
include(":core:common")
include(":core:database")
include(":core:network")
include(":domain")
include(":data")
include(":gstengine")
include(":feature:voicebilling")
include(":feature:inventory")
include(":feature:invoice")
include(":feature:reports")

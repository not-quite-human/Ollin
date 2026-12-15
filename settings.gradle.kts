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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Ollin"

include(":app")
include(":core:model")
include(":core:limits")
include(":core:designsystem")
include(":core:data")
include(":feature:dashboard")
include(":feature:settings")
include(":core:database")
include(":feature:setup")
include(":core:security")
include(":feature:credentials")
include(":feature:actions")
include(":feature:alerts")
include(":core:network")
include(":connector:cloudflare")
include(":connector:render")
include(":connector:neon")
include(":connector:supabase")
include(":connector:gemini")
include(":connector:duckdns")
include(":widget")

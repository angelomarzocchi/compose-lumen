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
        // compose-glass: LightMenu's stretch is the glass's own.
        maven("https://jitpack.io") {
            content { includeGroup("com.github.angelomarzocchi") }
        }
    }
}

rootProject.name = "compose-lumen"

// compose-glass from its own sources when they sit next to this repository: lumen then builds against
// glass as it is being changed. Elsewhere (CI, JitPack), or with -Plumen.glassFromJitPack=true, it comes
// from JitPack. Not when this build is itself included by glass's: the two would include each other.
if (gradle.parent == null &&
    file("../compose-glass/settings.gradle.kts").exists() &&
    providers.gradleProperty("lumen.glassFromJitPack").orNull != "true"
) {
    includeBuild("../compose-glass") {
        dependencySubstitution {
            substitute(module("com.github.angelomarzocchi:compose-glass")).using(project(":glass"))
        }
    }
}
include(":lumen")
include(":demo")

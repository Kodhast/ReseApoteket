pluginManagement {
    repositories {
        google()
        // Googles spegel av Maven Central först: Central svarar ofta 429 i CI. Central ligger kvar sist,
        // för versioner som spegeln inte har än.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        // Komponentbiblioteket android-ui (skill android:android-gradle-logic → GitHub Packages).
        // exclusiveContent: se.kodhast.ui hämtas bara härifrån. Annars frågas Maven Central först,
        // och en 429 därifrån fäller bygget innan GitHub Packages ens prövas.
        exclusiveContent {
            forRepository {
                maven("https://maven.pkg.github.com/Kodhast/android-ui") {
                    name = "androidUi"
                    credentials {
                        username = providers.environmentVariable("GPR_USER")
                            .orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
                        password = providers.environmentVariable("GPR_TOKEN")
                            .orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
                    }
                }
            }
            filter { includeGroup("se.kodhast.ui") }
        }
        mavenCentral()
    }
}

rootProject.name = "ReseApoteket"
include(":core", ":app")

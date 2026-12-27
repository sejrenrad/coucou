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
        // The copy of Maven Central that Google keeps: the original often refuses these large files to GitHub ("too many requests").
        maven("https://maven-central.storage-download.googleapis.com/maven2") { content { includeGroup("org.robolectric") } }
        mavenCentral()
    }
}

rootProject.name = "Coucou"
include(":app")

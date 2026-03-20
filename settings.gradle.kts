pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolution {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://clover.jfrog.io/artifactory/public") }
    }
}

rootProject.name = "Clever"
include(":app")

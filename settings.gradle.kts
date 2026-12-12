dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(
    ":acidify-core",
    ":acidify-bot",
    ":acidify-js",
    ":yogurt",
)

rootProject.name = "acidify"

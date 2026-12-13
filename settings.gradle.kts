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
    ":acidify-milky-bridge",
    ":acidify-js-ksp",
    ":acidify-js",
    ":yogurt",
    ":yogurt-jvm",
)

rootProject.name = "acidify"

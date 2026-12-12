@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.ExplicitApiMode
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("buildsrc.convention.kotlin-multiplatform")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlinx.atomicfu)
}

version = "2.0.0-SNAPSHOT"

kotlin {
    explicitApi = ExplicitApiMode.Disabled

    applyDefaultHierarchyTemplate {
        common {
            group("posix") {
                withLinux()
                withMacos()
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":acidify-bot"))
            implementation(project(":acidify-milky-bridge"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.bundles.ktor.client)
            implementation(libs.bundles.ktor.server)
            implementation(libs.acidify.codec)
            implementation(libs.ktfs)
            implementation(libs.qr.matrix)
            implementation(libs.mordant)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.client.java)
            implementation(libs.logback.classic)
        }
        mingwMain.dependencies {
            implementation(libs.ktor.client.winhttp)
        }
        appleMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        linuxMain.dependencies {
            implementation(libs.ktor.client.curl)
        }
    }

    targets.withType<KotlinNativeTarget> {
        binaries {
            executable {
                entryPoint = "org.ntqqrev.yogurt.main"
            }
        }
    }

    mingwX64 {
        binaries.all {
            linkerOpts(
                "-Wl,-Bstatic",
                "-lstdc++",
                "-lgcc",
                "-Wl,-Bdynamic",
            )
        }
    }
}

tasks.register<JavaExec>("runJvm") {
    group = "application"
    description = "Runs Yogurt on the JVM"
    mainClass.set("org.ntqqrev.yogurt.Main")
    val jvmTarget = kotlin.jvm()
    val mainCompilation = jvmTarget.compilations.getByName("main")
    classpath(
        mainCompilation.output.allOutputs,
        configurations.getByName("jvmRuntimeClasspath"),
    )
    workingDir = projectDir
    standardInput = System.`in`
}

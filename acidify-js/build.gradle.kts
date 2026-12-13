plugins {
    kotlin("multiplatform")
    alias(libs.plugins.ksp)
}

group = "org.ntqqrev"
version = "2.0.0-SNAPSHOT"

kotlin {
    explicitApi()

    js {
        nodejs()
        useEsModules()
        binaries.library()
        generateTypeScriptDefinitions()
        compilerOptions {
            freeCompilerArgs.add("-Xes-long-as-bigint")
            freeCompilerArgs.add("-Xenable-implementing-interfaces-from-typescript")
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xconsistent-data-class-copy-visibility")
    }

    sourceSets {
        jsMain.dependencies {
            implementation(project(":acidify-core"))
            implementation(libs.kotlinx.coroutines)
        }
        all {
            languageSettings.optIn("kotlin.js.ExperimentalJsExport")
            languageSettings.optIn("kotlin.js.ExperimentalJsStatic")
        }
    }
}

dependencies {
    add("kspJs", project(":acidify-js-ksp"))
}

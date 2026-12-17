plugins {
    kotlin("multiplatform")
    alias(libs.plugins.kotlin.js.plain.objects)
    alias(libs.plugins.ksp)
}

group = "org.ntqqrev"
version = providers.gradleProperty("acidify.version").get()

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
            freeCompilerArgs.add("-Xir-minimized-member-names=false")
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

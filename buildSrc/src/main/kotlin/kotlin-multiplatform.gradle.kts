package buildsrc.convention

plugins {
    kotlin("multiplatform")
}

kotlin {
    explicitApi()

    jvm()

    val actionsTarget = System.getenv("GITHUB_ACTIONS_BUILD_TARGET")
    when (actionsTarget) {
        "jvm" -> {}
        "mingwX64" -> mingwX64()
        "macosArm64" -> macosArm64()
        "linuxX64" -> linuxX64()
        "linuxArm64" -> linuxArm64()
        else -> {
            mingwX64()
            macosArm64()
            linuxX64()
            linuxArm64()
        }
    }

    jvmToolchain(25)

    compilerOptions {
        freeCompilerArgs.add("-Xconsistent-data-class-copy-visibility")
    }
}

plugins {
    kotlin("jvm")
    application
    alias(libs.plugins.shadow)
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass = "JvmMain"
}

tasks.withType<JavaExec> {
    standardInput = System.`in`
}

dependencies {
    implementation(project(":yogurt"))
}

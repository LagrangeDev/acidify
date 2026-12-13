plugins {
    kotlin("jvm")
}

group = "org.ntqqrev"
version = providers.gradleProperty("acidify.version").get()

kotlin {
    jvmToolchain(25)
}

dependencies {
    implementation(libs.ksp.api)
}

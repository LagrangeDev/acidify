plugins {
    kotlin("jvm")
}

group = "org.ntqqrev"
version = "2.0.0-SNAPSHOT"

kotlin {
    jvmToolchain(25)
}

dependencies {
    implementation(libs.ksp.api)
}

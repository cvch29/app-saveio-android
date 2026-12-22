plugins {
    id("saveio.jvm.library")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:validation"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(project(":core:testing"))
}

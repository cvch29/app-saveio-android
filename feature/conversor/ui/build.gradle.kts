plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.conversor.ui"
}

dependencies {
    implementation(project(":feature:conversor:domain"))
    implementation(project(":core:money"))
    implementation(project(":core:storage"))
}

plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.calendario.ui"
}

dependencies {
    implementation(project(":feature:calendario:domain"))
    implementation(project(":core:datetime"))
}

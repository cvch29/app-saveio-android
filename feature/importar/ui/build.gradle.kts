plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.importar.ui"
}

dependencies {
    implementation(project(":feature:importar:domain"))
    implementation(libs.androidx.activity.compose)
}

plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.seguridad.ui"
}

dependencies {
    implementation(project(":feature:seguridad:domain"))
    api(project(":core:security"))
    implementation(libs.androidx.activity.compose)
}

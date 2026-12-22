plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.tendencias.ui"
}

dependencies {
    implementation(project(":feature:tendencias:domain"))
    implementation(project(":core:datetime"))
}

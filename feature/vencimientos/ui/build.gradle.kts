plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.vencimientos.ui"
}

dependencies {
    implementation(project(":feature:vencimientos:domain"))
    implementation(project(":core:storage"))
}

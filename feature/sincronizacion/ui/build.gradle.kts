plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.sincronizacion.ui"
}

dependencies {
    api(project(":feature:sincronizacion:domain"))
    implementation(project(":core:storage"))
}

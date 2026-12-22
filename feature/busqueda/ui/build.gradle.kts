plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.busqueda.ui"
}

dependencies {
    implementation(project(":feature:busqueda:domain"))
}

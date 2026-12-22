plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.presupuestos.ui"
}

dependencies {
    implementation(project(":feature:presupuestos:domain"))
    implementation(project(":core:datetime"))
}

plugins {
    id("saveio.feature.ui")
}

android {
    namespace = "com.savefinancial.saveio.feature.ajustes.ui"
}

dependencies {
    implementation(project(":feature:ajustes:domain"))
    api(project(":core:featureflags"))
    implementation(project(":core:money"))
}

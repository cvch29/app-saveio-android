plugins {
    id("saveio.android.library")
}

android {
    namespace = "com.savefinancial.saveio.core.storage"
}

dependencies {
    api(project(":core:common"))
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.mockito.core)
}

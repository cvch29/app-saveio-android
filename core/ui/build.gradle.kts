plugins {
    id("saveio.android.compose")
}

android {
    namespace = "com.savefinancial.saveio.core.ui"
}

dependencies {
    api(project(":core:designsystem"))
    implementation(project(":data"))
    api(project(":domain"))
    api(project(":core:common"))
    implementation(project(":core:network"))
    implementation(libs.kotlinx.coroutines.core)
}

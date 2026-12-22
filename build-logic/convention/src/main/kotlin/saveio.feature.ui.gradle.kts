plugins {
    id("saveio.android.compose")
}

dependencies {
    "implementation"(project(":core:designsystem"))
    "implementation"(project(":core:ui"))
    "implementation"(project(":core:common"))
    "implementation"(project(":data"))
    "implementation"(libreria("androidx-core-ktx"))
    "implementation"(libreria("androidx-lifecycle-runtime-compose"))
    "implementation"(libreria("kotlinx-coroutines-core"))
}

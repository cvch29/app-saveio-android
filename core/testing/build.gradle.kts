plugins {
    id("saveio.jvm.library")
}

dependencies {
    api(project(":core:common"))
    testImplementation(libs.kotlinx.coroutines.test)
}

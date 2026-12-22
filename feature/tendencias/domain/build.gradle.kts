plugins {
    id("saveio.jvm.library")
}

dependencies {
    api(project(":domain"))
    implementation(project(":core:datetime"))
}

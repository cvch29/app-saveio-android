plugins {
    id("saveio.jvm.library")
}

dependencies {
    implementation(project(":core:datetime"))
    api(project(":domain"))
    implementation(project(":core:money"))
}

plugins {
    id("saveio.jvm.library")
}

dependencies {
    api(project(":core:money"))
    implementation(project(":core:common"))
    testImplementation(project(":core:testing"))
}

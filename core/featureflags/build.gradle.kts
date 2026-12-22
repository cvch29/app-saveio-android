plugins {
    id("saveio.jvm.library")
}

dependencies {
    implementation(project(":core:common"))
    testImplementation(project(":core:testing"))
}

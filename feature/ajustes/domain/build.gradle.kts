plugins {
    id("saveio.jvm.library")
}

dependencies {
    api(project(":core:common"))
    api(project(":core:money"))
    testImplementation(project(":core:testing"))
}

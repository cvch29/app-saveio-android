plugins {
    id("saveio.jvm.library")
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:logging"))
    testImplementation(project(":core:testing"))
}

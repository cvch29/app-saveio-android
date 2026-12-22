plugins {
    id("saveio.jvm.library")
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:security"))
    testImplementation(project(":core:testing"))
}

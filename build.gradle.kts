plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

listOf("Personal", "Negocios").forEach { edicion ->
    tasks.register("jacoco${edicion}Report") {
        group = "verification"
        description = "Cobertura JaCoCo de todos los módulos con la edición $edicion"
        dependsOn(
            ":app:create${edicion}DebugUnitTestCoverageReport",
            ":data:createDebugUnitTestCoverageReport",
            ":domain:jacocoTestReport",
        )
    }
}

tasks.register("jacocoTestReport") {
    group = "verification"
    description = "Cobertura JaCoCo de todos los módulos y ediciones"
    dependsOn("jacocoPersonalReport", "jacocoNegociosReport")
}

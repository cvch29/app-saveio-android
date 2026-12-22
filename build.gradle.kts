plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

fun Project.tareasDeCobertura(edicion: String): List<String> = subprojects.filter { it.buildFile.exists() && it.file("src/test").isDirectory }.mapNotNull { p ->
    when {
        p.path == ":app" -> ":app:create${edicion}DebugUnitTestCoverageReport"
        p.plugins.hasPlugin("com.android.library") -> "${p.path}:createDebugUnitTestCoverageReport"
        p.plugins.hasPlugin("org.jetbrains.kotlin.jvm") -> "${p.path}:jacocoTestReport"
        else -> null
    }
}

listOf("Personal", "Negocios").forEach { edicion ->
    tasks.register("jacoco${edicion}Report") {
        group = "verification"
        description = "Cobertura JaCoCo de todos los módulos con la edición $edicion"
        dependsOn(provider { tareasDeCobertura(edicion) })
    }
}

tasks.register("jacocoTestReport") {
    group = "verification"
    description = "Cobertura JaCoCo de todos los módulos y ediciones"
    dependsOn("jacocoPersonalReport", "jacocoNegociosReport")
}

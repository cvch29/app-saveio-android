buildscript {
    dependencies {
        constraints {
            classpath("org.bouncycastle:bcprov-jdk18on:1.87")
            classpath("org.bouncycastle:bcpkix-jdk18on:1.87")
            classpath("org.bouncycastle:bcutil-jdk18on:1.87")
            classpath("com.google.guava:guava:33.7.2-jre")
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

val versionesSeguras = listOf("bcprov", "bcpkix", "bcutil").map { "org.bouncycastle:$it-jdk18on:1.87" } + "com.google.guava:guava:33.7.2-jre"

allprojects {
    val project = this
    configurations.matching { it.name == "androidLintTool" }.configureEach {
        val cfg = name
        versionesSeguras.forEach { project.dependencies.constraints.add(cfg, it) }
    }
}

fun Project.tareasDeCobertura(): List<String> = subprojects.filter { it.buildFile.exists() && it.file("src/test").isDirectory }.mapNotNull { p ->
    when {
        p.plugins.hasPlugin("com.android.application") || p.plugins.hasPlugin("com.android.library") -> "${p.path}:createDebugUnitTestCoverageReport"
        p.plugins.hasPlugin("org.jetbrains.kotlin.jvm") -> "${p.path}:jacocoTestReport"
        else -> null
    }
}

tasks.register("jacocoUnitTestReport") {
    group = "verification"
    description = "Pruebas unitarias y cobertura JaCoCo de todos los módulos"
    dependsOn(provider { tareasDeCobertura() })
}

tasks.register("prCheck") {
    group = "verification"
    description = "Lint, pruebas con cobertura y armado debug, igual que el PR"
    dependsOn(":app:lintDebug", "jacocoUnitTestReport", ":app:assembleDebug")
}

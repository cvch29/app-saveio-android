pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    versionCatalogs {
        create("terceros") {
            from(files("gradle/terceros.versions.toml"))
        }
    }
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "app-saveio-android"
include(
    ":app",
    ":data",
    ":domain",
    ":core:common",
    ":core:money",
    ":core:datetime",
    ":core:validation",
    ":core:logging",
    ":core:network",
    ":core:security",
    ":core:featureflags",
    ":core:analytics",
    ":core:testing",
    ":core:storage",
    ":core:designsystem",
    ":core:ui",
    ":feature:presupuestos:domain",
    ":feature:presupuestos:ui",
    ":feature:tendencias:domain",
    ":feature:tendencias:ui",
    ":feature:calendario:domain",
    ":feature:calendario:ui",
    ":feature:busqueda:domain",
    ":feature:busqueda:ui",
    ":feature:vencimientos:domain",
    ":feature:vencimientos:ui",
    ":feature:seguridad:domain",
    ":feature:seguridad:ui",
    ":feature:importar:domain",
    ":feature:importar:ui",
    ":feature:conversor:domain",
    ":feature:conversor:ui",
    ":feature:sincronizacion:domain",
    ":feature:sincronizacion:ui",
    ":feature:ajustes:domain",
    ":feature:ajustes:ui",
    ":carga-dependencias",
)

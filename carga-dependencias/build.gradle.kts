plugins {
    id("saveio.android.library")
}

android {
    namespace = "com.savefinancial.saveio.carga"
}

val terceros = extensions.getByType<VersionCatalogsExtension>().named("terceros")

dependencies {
    terceros.libraryAliases.forEach { alias ->
        add(if (alias.startsWith("test.")) "testImplementation" else "implementation", terceros.findLibrary(alias).get())
    }
}

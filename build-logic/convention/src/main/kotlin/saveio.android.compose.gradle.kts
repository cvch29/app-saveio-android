plugins {
    id("saveio.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    buildFeatures {
        compose = true
    }
}

dependencies {
    val bom = platform(libreria("compose-bom"))
    "implementation"(bom)
    "implementation"(libreria("compose-ui"))
    "implementation"(libreria("compose-foundation"))
    "implementation"(libreria("compose-material3"))
    "implementation"(libreria("compose-ui-tooling-preview"))
    "debugImplementation"(libreria("compose-ui-tooling"))
}

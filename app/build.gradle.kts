plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun secret(name: String): String? =
    (project.findProperty(name) as String?) ?: System.getenv(name)

val releaseKeystore = secret("KEYSTORE_PATH")?.let { file(it) }?.takeIf { it.exists() }

android {
    namespace = "com.savefinancial.saveio"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.savefinancial.saveio"
        minSdk = 26
        targetSdk = 37
        versionCode = (secret("versionCode") ?: secret("VERSION_CODE") ?: "1").toInt()
        versionName = secret("versionName") ?: secret("VERSION_NAME") ?: "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "edicion"
    productFlavors {
        create("personal") {
            dimension = "edicion"
            isDefault = true
            manifestPlaceholders["authScheme"] = "saveio"
            buildConfigField("String", "AUTH_SCHEME", "\"saveio\"")
        }
        create("negocios") {
            dimension = "edicion"
            applicationIdSuffix = ".negocios"
            manifestPlaceholders["authScheme"] = "saveionegocios"
            buildConfigField("String", "AUTH_SCHEME", "\"saveionegocios\"")
        }
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = secret("KEYSTORE_PASSWORD")
                keyAlias = secret("KEYSTORE_ALIAS")
                keyPassword = secret("KEY_PASSWORD") ?: secret("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        checkDependencies = true
    }
}

dependencies {
    implementation(project(":data"))
    implementation(project(":domain"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:storage"))
    implementation(project(":core:featureflags"))
    implementation(project(":core:logging"))
    implementation(project(":core:analytics"))
    implementation(project(":feature:presupuestos:domain"))
    implementation(project(":feature:presupuestos:ui"))
    implementation(project(":feature:tendencias:domain"))
    implementation(project(":feature:tendencias:ui"))
    implementation(project(":feature:calendario:domain"))
    implementation(project(":feature:calendario:ui"))
    implementation(project(":feature:busqueda:domain"))
    implementation(project(":feature:busqueda:ui"))
    implementation(project(":feature:vencimientos:domain"))
    implementation(project(":feature:vencimientos:ui"))
    implementation(project(":feature:seguridad:domain"))
    implementation(project(":feature:seguridad:ui"))
    implementation(project(":feature:importar:domain"))
    implementation(project(":feature:importar:ui"))
    implementation(project(":feature:conversor:domain"))
    implementation(project(":feature:conversor:ui"))
    implementation(project(":feature:sincronizacion:domain"))
    implementation(project(":feature:sincronizacion:ui"))
    implementation(project(":feature:ajustes:domain"))
    implementation(project(":feature:ajustes:ui"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.splashscreen)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.realtime)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}

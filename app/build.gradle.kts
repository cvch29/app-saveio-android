import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun secret(name: String): String? =
    (project.findProperty(name) as String?) ?: System.getenv(name)

val envProperties = Properties().apply {
    rootProject.file("env.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

fun env(key: String): String? =
    envProperties.getProperty(key)?.let { secret(it) }?.takeIf { it.isNotEmpty() }
        ?: envProperties.getProperty("$key.default")?.removeSurrounding("\"")

fun buildConfigName(key: String): String =
    key.replace(Regex("([a-z])([A-Z])"), "$1_$2").replace('.', '_').uppercase()

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", "\\n") + "\""

val signingKeys = setOf("store.file", "ci.store", "ci.keyAlias", "ci.keyPwd", "version.code", "version.name")
val buildConfigKeys = envProperties.stringPropertyNames().filter { !it.endsWith(".default") && it !in signingKeys }.sorted()
val releaseKeystore = envProperties.getProperty("store.file")?.let { rootProject.file(it) }?.takeIf { it.exists() }
val chaosSdkKey = providers.environmentVariable("CHAOS_SDK_KEY").getOrElse("")
val chaosSdk = rootDir.resolve(providers.environmentVariable("CHAOS_SDK_PATH").getOrElse("../mobile-chaos-sdk/android")).resolve("chaos-sdk")
val chaosSdkAvailable = chaosSdk.resolve("src/main/kotlin").isDirectory

android {
    namespace = "com.savefinancial.saveio"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.savefinancial.saveio"
        minSdk = 26
        targetSdk = 37
        versionCode = (secret("versionCode") ?: env("version.code") ?: "1").toInt()
        versionName = secret("versionName") ?: env("version.name") ?: "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["authScheme"] = "saveio"
        buildConfigField("String", "AUTH_SCHEME", "\"saveio\"")
        buildConfigKeys.forEach { buildConfigField("String", buildConfigName(it), buildConfigString(env(it) ?: "")) }
    }

    signingConfigs {
        if (releaseKeystore != null) {
            val missing = listOf("ci.store", "ci.keyAlias").filter { env(it) == null }.map { envProperties.getProperty(it) }
            if (missing.isNotEmpty()) throw GradleException("Firma release: existe ${releaseKeystore.name} pero faltan las variables ${missing.joinToString()}")
            create("release") {
                storeFile = releaseKeystore
                storePassword = env("ci.store")
                keyAlias = env("ci.keyAlias")
                keyPassword = env("ci.keyPwd") ?: env("ci.store")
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
        create("chaos") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            buildConfigField("boolean", "CHAOS_TESTING_BUILD", "true")
            buildConfigField("String", "CHAOS_SDK_KEY", "\"$chaosSdkKey\"")
            if (chaosSdkAvailable) proguardFile(chaosSdk.resolve("consumer-rules.pro"))
        }
    }

    sourceSets {
        getByName("debug").kotlin.directories.add("src/standard/java")
        getByName("release").kotlin.directories.add("src/standard/java")
        if (chaosSdkAvailable) getByName("chaos").kotlin.directories.add(chaosSdk.resolve("src/main/kotlin").path)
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

tasks.matching { it.name == "preChaosBuild" }.configureEach {
    val sdk = chaosSdkAvailable
    val key = chaosSdkKey
    doFirst {
        check(sdk) { "Build chaos sin mobile-chaos-sdk: define CHAOS_SDK_PATH o clona el SDK junto al repo" }
        check(Regex("^([0-9a-fA-F]{2}){32,}$").matches(key)) { "Build chaos sin CHAOS_SDK_KEY (hex, al menos 32 bytes)" }
    }
}

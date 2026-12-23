plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.compose.compiler.gradle.plugin)
    implementation(libs.serialization.gradle.plugin)
    constraints {
        implementation("org.bouncycastle:bcprov-jdk18on:1.87")
        implementation("org.bouncycastle:bcpkix-jdk18on:1.87")
        implementation("org.bouncycastle:bcutil-jdk18on:1.87")
        implementation("com.google.guava:guava:33.7.2-jre")
    }
}

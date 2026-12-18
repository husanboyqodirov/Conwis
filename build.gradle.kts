// Top-level build file. Module settings live in app/build.gradle.kts and
// library versions in gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.services) apply false
    // Not applied: only puts a newer Kotlin compiler on the classpath for
    // AGP's built-in Kotlin support.
    alias(libs.plugins.kotlin.android) apply false
}

plugins {
    alias(libs.plugins.ollin.android.library)
    alias(libs.plugins.ollin.hilt)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":core:network"))
    implementation(libs.ktor.client.core)
    testImplementation(libs.ktor.client.mock)
}

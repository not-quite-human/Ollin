plugins {
    alias(libs.plugins.ollin.android.library)
    alias(libs.plugins.ollin.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    buildFeatures { buildConfig = true }
}

dependencies {
    api(project(":core:model"))
    api(project(":core:security"))
    api(libs.ktor.client.core)
    api(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    testImplementation(libs.ktor.client.mock)
}

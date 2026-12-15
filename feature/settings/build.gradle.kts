plugins {
    alias(libs.plugins.ollin.android.feature)
}

dependencies {
    implementation(project(":core:data"))
    implementation(libs.androidx.biometric)
}

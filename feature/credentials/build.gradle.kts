plugins {
    alias(libs.plugins.ollin.android.feature)
    alias(libs.plugins.ollin.roborazzi)
}

dependencies {
    implementation(project(":core:data"))
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment.ktx)
}

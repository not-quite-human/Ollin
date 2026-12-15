plugins {
    alias(libs.plugins.ollin.android.feature)
}

dependencies {
    implementation(project(":core:data"))
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}

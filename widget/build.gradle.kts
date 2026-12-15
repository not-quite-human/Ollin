plugins {
    alias(libs.plugins.ollin.android.library)
    alias(libs.plugins.ollin.android.compose)
    alias(libs.plugins.ollin.hilt)
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
}

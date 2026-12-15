plugins {
    alias(libs.plugins.ollin.android.library)
    alias(libs.plugins.ollin.android.compose)
    alias(libs.plugins.ollin.roborazzi)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:limits"))
}

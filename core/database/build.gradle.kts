plugins {
    alias(libs.plugins.ollin.android.library)
    alias(libs.plugins.ollin.hilt)
    alias(libs.plugins.ollin.room)
}

dependencies {
    api(project(":core:model"))
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
}

plugins {
    alias(libs.plugins.ollin.android.library)
    alias(libs.plugins.ollin.hilt)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:limits"))
    implementation(project(":core:database"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
}

plugins {
    alias(libs.plugins.ollin.android.library)
    alias(libs.plugins.ollin.hilt)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:limits"))
    api(project(":core:database"))
    api(project(":core:security"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
}

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "dev.ollin.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
    compileOnly(libs.roborazzi.gradlePlugin)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(gradleTestKit())
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "ollin.android.application"
            implementationClass = "dev.ollin.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "ollin.android.library"
            implementationClass = "dev.ollin.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "ollin.android.compose"
            implementationClass = "dev.ollin.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "ollin.android.feature"
            implementationClass = "dev.ollin.buildlogic.AndroidFeatureConventionPlugin"
        }
        register("hilt") {
            id = "ollin.hilt"
            implementationClass = "dev.ollin.buildlogic.HiltConventionPlugin"
        }
        register("room") {
            id = "ollin.room"
            implementationClass = "dev.ollin.buildlogic.RoomConventionPlugin"
        }
        register("jvmLibrary") {
            id = "ollin.jvm.library"
            implementationClass = "dev.ollin.buildlogic.JvmLibraryConventionPlugin"
        }
        register("roborazzi") {
            id = "ollin.roborazzi"
            implementationClass = "dev.ollin.buildlogic.RoborazziConventionPlugin"
        }
        register("brand") {
            id = "ollin.brand"
            implementationClass = "dev.ollin.buildlogic.BrandConventionPlugin"
        }
    }
}

plugins {
    alias(libs.plugins.ollin.android.application)
    alias(libs.plugins.ollin.android.compose)
    alias(libs.plugins.ollin.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dev.ollin.app"

    defaultConfig {
        applicationId = "dev.ollin"
        // Versions come only from the release workflow (docs/ACTIONS.md §6); never bump by hand.
        versionCode = System.getenv("APP_VERSION_CODE")?.toInt() ?: 1
        versionName = System.getenv("APP_VERSION_NAME") ?: "0.0.0-dev"
        buildConfigField("String", "LIMITS_URL", "\"${providers.gradleProperty("ollin.limitsUrl").get()}\"")
    }

    signingConfigs {
        create("release") {
            System.getenv("APP_KEYSTORE_PATH")?.let { path ->
                storeFile = file(path)
                storePassword = System.getenv("APP_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("APP_KEY_ALIAS")
                keyPassword = System.getenv("APP_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (System.getenv("APP_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:limits"))
    implementation(project(":core:data"))
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:setup"))
    implementation(project(":feature:credentials"))
    implementation(project(":feature:actions"))
    implementation(project(":feature:alerts"))
    implementation(project(":widget"))
    implementation(project(":connector:cloudflare"))
    implementation(project(":connector:render"))
    implementation(project(":connector:neon"))
    implementation(project(":connector:supabase"))
    implementation(project(":connector:gemini"))
    implementation(project(":connector:duckdns"))
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material3.navigationSuite)
    implementation(libs.kotlinx.serialization.json)
}

// TEMP(debug): show assertion messages in the CI log; removed before merge.
tasks.withType<Test>().configureEach {
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}

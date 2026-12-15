package dev.ollin.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                configureKotlinAndroid(this)
                // Module namespace from the path: ":core:limits" -> "dev.ollin.core.limits".
                namespace = "dev.ollin" + path.replace(':', '.').replace('-', '_')
                testOptions.targetSdk = OllinSdk.TARGET
                lint.targetSdk = OllinSdk.TARGET
            }
        }
}

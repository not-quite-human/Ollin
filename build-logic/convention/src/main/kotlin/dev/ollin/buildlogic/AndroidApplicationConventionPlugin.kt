package dev.ollin.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("com.android.application")
            extensions.configure<ApplicationExtension> {
                configureKotlinAndroid(this)
                defaultConfig.targetSdk = OllinSdk.TARGET
            }
            configureLimitsAssets()
        }

    /**
     * `copyLimitsToAssets`: the bundled limits file is a generated assets source of every variant,
     * so AGP runs the copy before merging assets (no manual preBuild wiring needed).
     */
    private fun Project.configureLimitsAssets() {
        val umbrella =
            tasks.register("copyLimitsToAssets") {
                group = "build"
                description = "Copies limits/limits.json into the assets of every variant."
            }
        val limits = rootProject.layout.projectDirectory.file("limits/limits.json")
        extensions.configure<ApplicationAndroidComponentsExtension> {
            onVariants { variant ->
                val name = variant.name.replaceFirstChar { it.uppercase() }
                val copy =
                    tasks.register<CopyLimitsTask>("copyLimitsToAssets$name") {
                        limitsFile.set(limits)
                    }
                variant.sources.assets?.addGeneratedSourceDirectory(copy, CopyLimitsTask::outputDir)
                umbrella.configure { dependsOn(copy) }
            }
        }
    }
}

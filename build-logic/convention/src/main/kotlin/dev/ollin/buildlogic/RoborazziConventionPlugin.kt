package dev.ollin.buildlogic

import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class RoborazziConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("roborazzi"))
            extensions.configure<RoborazziExtension> {
                // The screenshot workflow commits references from **/src/test/snapshots/**.
                outputDir.set(layout.projectDirectory.dir("src/test/snapshots"))
            }
            dependencies {
                add("testImplementation", libs.lib("roborazzi"))
                add("testImplementation", libs.lib("roborazzi-compose"))
                add("testImplementation", libs.lib("roborazzi-rule"))
            }
        }
}

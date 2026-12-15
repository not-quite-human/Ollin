package dev.ollin.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register

/** Applied to the root project only. Registers `brandCheck` and hooks it into `check`. */
class BrandConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            require(this == rootProject) { "ollin.brand must be applied to the root project" }
            pluginManager.apply("base")
            val brandCheck =
                tasks.register<BrandCheckTask>("brandCheck") {
                    group = "verification"
                    description = "Fails if a service name from limits/limits.json appears in resources or store text."
                    limitsFile.set(layout.projectDirectory.file("limits/limits.json"))
                    rootDirectory.set(layout.projectDirectory)
                    scannedFiles.from(
                        fileTree(layout.projectDirectory) {
                            include("**/src/main/res/**", "fastlane/metadata/**", "play/**")
                            exclude("**/build/**", "build-logic/**", ".gradle/**")
                        },
                    )
                    report.set(layout.buildDirectory.file("reports/brandCheck/brandCheck.txt"))
                }
            tasks.named("check") { dependsOn(brandCheck) }
            Unit
        }
}

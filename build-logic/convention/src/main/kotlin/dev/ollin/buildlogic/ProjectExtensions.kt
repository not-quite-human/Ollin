package dev.ollin.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).orElseThrow { IllegalStateException("No library '$alias' in libs.versions.toml") }

internal fun VersionCatalog.pluginId(alias: String): String =
    findPlugin(alias).orElseThrow { IllegalStateException("No plugin '$alias' in libs.versions.toml") }.get().pluginId

internal object OllinSdk {
    const val COMPILE = 37

    // Compose 1.13 (BOM 2026.12.00) requires compiling against 37.1 or later.
    const val COMPILE_MINOR = 1
    const val TARGET = 37
    const val MIN = 26
}

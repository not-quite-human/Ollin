package dev.ollin.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Fails when a service `displayName` from limits/limits.json appears in Android resources or
 * store-listing text. See .claude/rules/brand.md: fix the content, never add exceptions here.
 */
@CacheableTask
abstract class BrandCheckTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val limitsFile: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val scannedFiles: ConfigurableFileCollection

    @get:Internal
    abstract val rootDirectory: DirectoryProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val names = BrandScanner.displayNames(limitsFile.get().asFile.readText())
        if (names.isEmpty()) throw GradleException("brandCheck: no displayName found in ${limitsFile.get().asFile}")
        val root = rootDirectory.get().asFile
        val findings = BrandScanner.scan(names, scannedFiles.files)
        val lines = findings.map { it.describe(root) }
        report.get().asFile.apply {
            parentFile.mkdirs()
            writeText(
                if (lines.isEmpty()) {
                    "brandCheck: OK (${names.size} names, ${scannedFiles.files.size} files)\n"
                } else {
                    lines.joinToString("\n", postfix = "\n")
                },
            )
        }
        if (lines.isNotEmpty()) {
            throw GradleException(
                "brandCheck: service names found in user-visible files (.claude/rules/brand.md):\n" +
                    lines.joinToString("\n") { "  $it" },
            )
        }
    }
}

package dev.ollin.buildlogic

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.util.Locale

/** One forbidden service name found in a user-visible file. */
data class BrandFinding(val file: File, val line: Int, val name: String, val inFileName: Boolean) {
    fun describe(root: File): String {
        val path = file.relativeToOrSelf(root).invariantSeparatorsPath
        return if (inFileName) "$path: file name contains \"$name\"" else "$path:$line: contains \"$name\""
    }
}

object BrandScanner {
    /** Every `displayName` string anywhere in limits.json. */
    fun displayNames(limitsJson: String): Set<String> {
        val names = mutableSetOf<String>()

        fun walk(element: JsonElement) {
            when (element) {
                is JsonObject -> {
                    element.forEach { (key, value) ->
                        if (key == "displayName" && value is JsonPrimitive && value.isString) {
                            value.content
                                .trim()
                                .takeIf { it.isNotEmpty() }
                                ?.let(names::add)
                        }
                        walk(value)
                    }
                }

                is JsonArray -> {
                    element.forEach(::walk)
                }

                else -> {
                    Unit
                }
            }
        }
        walk(Json.parseToJsonElement(limitsJson))
        return names
    }

    fun scan(names: Set<String>, files: Iterable<File>): List<BrandFinding> {
        if (names.isEmpty()) return emptyList()
        val needles = names.associateWith { it.lowercase(Locale.ROOT) }
        val findings = mutableListOf<BrandFinding>()
        for (file in files.filter { it.isFile }.sortedBy { it.path }) {
            val fileName = file.name.lowercase(Locale.ROOT)
            for ((name, needle) in needles) {
                val compact = needle.replace(" ", "")
                val snake = needle.replace(' ', '_')
                if (fileName.contains(compact) || fileName.contains(snake)) {
                    findings += BrandFinding(file, 0, name, inFileName = true)
                }
            }
            if (!file.isText()) continue
            file.readLines().forEachIndexed { index, raw ->
                val line = raw.lowercase(Locale.ROOT)
                for ((name, needle) in needles) {
                    if (line.contains(needle)) findings += BrandFinding(file, index + 1, name, inFileName = false)
                }
            }
        }
        return findings
    }

    private val textExtensions = setOf("xml", "txt", "md", "json", "html", "properties")

    private fun File.isText() = extension.lowercase(Locale.ROOT) in textExtensions
}

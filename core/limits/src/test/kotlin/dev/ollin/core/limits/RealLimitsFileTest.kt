package dev.ollin.core.limits

import dev.ollin.core.model.MetricSource
import org.junit.Test
import java.io.File
import java.time.ZoneId
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Parses the real repo-root limits/limits.json. The publish workflow runs this before anything
 * goes live, so a file the app cannot read is never published.
 */
class RealLimitsFileTest {
    private val file: File = File(checkNotNull(System.getProperty("ollin.repoRoot")) { "ollin.repoRoot not set" }, "limits/limits.json")

    private val config: LimitsConfig by lazy {
        LimitsParser.parse(file.readText()).getOrElse { fail("limits/limits.json does not parse: ${it.message}") }
    }

    @Test fun `real file parses and passes app validation`() {
        assertTrue(config.version >= 1)
        assertTrue(config.connectors.isNotEmpty())
    }

    @Test fun `every reset rule uses an IANA zone`() {
        config.connectors.flatMap { it.limits }.map { it.reset }.forEach { rule ->
            val zone: ZoneId? =
                when (rule) {
                    is ResetRule.Daily -> rule.zone
                    is ResetRule.Weekly -> rule.zone
                    is ResetRule.MonthlyCalendar -> rule.zone
                    else -> null
                }
            zone?.let { assertTrue(it.id == "UTC" || it.id.contains('/'), "offset zone: $it") }
        }
    }

    @Test fun `every source url is https`() {
        config.connectors.flatMap { it.sourceUrls }.forEach { assertTrue(it.startsWith("https://"), it) }
    }

    @Test fun `metrics without an api value are never labelled as api`() {
        // A null limit with an API source would render as a fake live number.
        config.connectors.flatMap { it.limits }.filter { it.limit == null }.forEach {
            assertTrue(it.source != MetricSource.API, "${it.key} has no limit but claims API data")
        }
    }
}

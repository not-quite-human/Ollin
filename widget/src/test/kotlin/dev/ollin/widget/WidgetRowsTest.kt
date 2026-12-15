package dev.ollin.widget

import dev.ollin.core.data.usage.MetricValue
import dev.ollin.core.data.usage.buildUsageItems
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import org.junit.Test
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WidgetRowsTest {
    private val config = LimitsParser.parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText()).getOrThrow()
    private val now = Instant.parse("2026-12-15T05:00:00Z")

    private val items =
        buildUsageItems(
            listOf(
                Connection(1, ConnectorId("serverless.cf-workers"), "API'm", now),
                Connection(2, ConnectorId("static-hosting.cf-pages"), "Portfolyo sitem", now),
                Connection(3, ConnectorId("dynamic-dns.duckdns"), "Evim", now),
            ),
            config,
            now,
            mapOf((1L to "requests") to MetricValue(90_000.0, MetricSource.API)),
        )

    @Test
    fun closestToLimitFirstAndOnlyRowsWithSomethingToShow() {
        val rows = widgetRows(items, max = 6)
        assertEquals("API'm", rows.first().nickname)
        assertEquals(90, rows.first().percent)
        // The no-limit DNS connection and the "no reset, no value" cards are left out.
        assertTrue(rows.none { it.nickname == "Evim" })
        assertTrue(rows.all { it.percent != null || it.nextReset != null })
    }

    @Test
    fun respectsTheRowCap() {
        assertEquals(1, widgetRows(items, max = 1).size)
    }

    @Test
    fun rowsNeverCarryAServiceName() {
        val names = config.connectors.map { it.displayName }
        val text = widgetRows(items, 6).joinToString { "${it.nickname} ${it.metric.tr} ${it.metric.en}" }
        assertTrue(names.none { text.contains(it, ignoreCase = true) })
    }
}

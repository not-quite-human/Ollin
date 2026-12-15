package dev.ollin.core.data.alerts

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

class AlertRulesTest {
    private val config =
        LimitsParser.parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText()).getOrThrow()
    private val now = Instant.parse("2026-12-15T05:00:00Z")

    private fun conn(id: Long, connector: String, error: String? = null) =
        Connection(id, ConnectorId(connector), "nick$id", Instant.parse("2026-12-01T00:00:00Z"), lastError = error)

    private fun alerts(vararg values: Pair<Pair<Long, String>, MetricValue>, connections: List<Connection>) =
        AlertRules.evaluate(buildUsageItems(connections, config, now, values.toMap()), now)

    @Test fun `warning at 80 percent, only critical at 95`() {
        val warn =
            alerts((1L to "requests") to MetricValue(81_000.0, MetricSource.API), connections = listOf(conn(1, "serverless.cf-workers")))
        assertEquals(listOf(AlertKind.USAGE_WARNING), warn.map { it.kind })
        assertEquals(81, warn.single().percent)
        val crit =
            alerts((1L to "requests") to MetricValue(96_000.0, MetricSource.API), connections = listOf(conn(1, "serverless.cf-workers")))
        assertEquals(listOf(AlertKind.USAGE_CRITICAL), crit.map { it.kind })
        assertTrue(warn.single().key != crit.single().key)
    }

    @Test fun `below the threshold there is nothing`() {
        val none = alerts((1L to "requests") to MetricValue(10.0, MetricSource.API), connections = listOf(conn(1, "serverless.cf-workers")))
        assertTrue(none.isEmpty())
    }

    @Test fun `expiry within three days alerts`() {
        val soon = MetricValue(28.0, MetricSource.API, expiresAt = Instant.parse("2026-12-17T00:00:00Z"))
        val result = alerts((1L to "expiry") to soon, connections = listOf(conn(1, "postgres.render")))
        assertEquals(AlertKind.EXPIRING, result.single().kind)
        assertEquals(Instant.parse("2026-12-17T00:00:00Z"), result.single().at)
        val later = MetricValue(5.0, MetricSource.API, expiresAt = Instant.parse("2027-01-10T00:00:00Z"))
        assertTrue(alerts((1L to "expiry") to later, connections = listOf(conn(1, "postgres.render"))).isEmpty())
    }

    @Test fun `rejected credentials alert once per connection, never for credential-less categories`() {
        val result = alerts(connections = listOf(conn(1, "postgres.neon", error = "auth"), conn(2, "ai-api.cf-workers-ai", error = "auth")))
        assertEquals(listOf(AlertKind.CREDENTIALS_REJECTED), result.map { it.kind })
        assertEquals(1L, result.single().connectionId)
    }

    @Test fun `alerts never carry a service name`() {
        val result =
            alerts((1L to "requests") to MetricValue(99_000.0, MetricSource.API), connections = listOf(conn(1, "serverless.cf-workers")))
        val names = config.connectors.map { it.displayName }
        val text = result.joinToString { "${it.nickname} ${it.metric?.tr} ${it.metric?.en} ${it.key}" }
        assertTrue(names.none { text.contains(it, ignoreCase = true) })
    }
}

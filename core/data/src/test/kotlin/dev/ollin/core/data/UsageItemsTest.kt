package dev.ollin.core.data

import dev.ollin.core.data.usage.MetricValue
import dev.ollin.core.data.usage.buildUsageItems
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import dev.ollin.core.model.UsageLevel
import org.junit.Test
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UsageItemsTest {
    private val config =
        LimitsParser
            .parse(
                File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText(),
            ).getOrThrow()
    private val now = Instant.parse("2026-12-15T05:00:00Z")

    private fun conn(id: Long, connector: String) =
        Connection(id, ConnectorId(connector), "nick$id", createdAt = Instant.parse("2026-12-01T00:00:00Z"))

    @Test fun `every limit of a connection becomes a card with a reset`() {
        val items = buildUsageItems(listOf(conn(1, "serverless.cf-workers")), config, now)
        val item = items.single()
        assertEquals(Instant.parse("2026-12-16T00:00:00Z"), item.nextReset)
        assertNull(item.value)
        assertEquals(UsageLevel.UNKNOWN, item.level)
    }

    @Test fun `expiry falls back to the resource creation time plus thirty days`() {
        val created = MetricValue(null, MetricSource.API, createdAt = Instant.parse("2026-12-01T00:00:00Z"))
        val item = buildUsageItems(listOf(conn(1, "postgres.render")), config, now, mapOf((1L to "expiry") to created)).single()
        assertEquals(Instant.parse("2026-12-31T00:00:00Z"), item.nextReset)
    }

    @Test fun `no expiry is invented before the service reports the resource`() {
        assertNull(buildUsageItems(listOf(conn(1, "postgres.render")), config, now).single().nextReset)
    }

    @Test fun `a reset reported by the service wins while it is in the future`() {
        val reported =
            MetricValue(5.0, MetricSource.LOCAL_ESTIMATE, resourceLabel = "blog", resetAt = Instant.parse("2026-12-20T00:00:00Z"))
        val item =
            buildUsageItems(listOf(conn(1, "postgres.neon")), config, now, mapOf((1L to "compute") to reported))
                .first { it.limit.key == "compute" }
        assertEquals(Instant.parse("2026-12-20T00:00:00Z"), item.nextReset)
        assertEquals("blog", item.resourceLabel)
        val stale = reported.copy(resetAt = Instant.parse("2026-12-01T00:00:00Z"))
        val fallback =
            buildUsageItems(listOf(conn(1, "postgres.neon")), config, now, mapOf((1L to "compute") to stale))
                .first { it.limit.key == "compute" }
        assertEquals(Instant.parse("2027-01-01T00:00:00Z"), fallback.nextReset)
    }

    @Test fun `closest to limit comes first`() {
        val items =
            buildUsageItems(
                listOf(conn(1, "serverless.cf-workers"), conn(2, "serverless.cf-workers")),
                config,
                now,
                mapOf(
                    (1L to "requests") to MetricValue(10_000.0, MetricSource.API),
                    (2L to "requests") to MetricValue(96_000.0, MetricSource.API),
                ),
            )
        assertEquals(listOf(2L, 1L), items.map { it.connection.id })
        assertEquals(UsageLevel.CRITICAL, items.first().level)
    }

    @Test fun `unknown connector ids are skipped`() {
        assertEquals(0, buildUsageItems(listOf(conn(1, "serverless.gone")), config, now).size)
    }
}

package dev.ollin.core.data.usage

import dev.ollin.core.limits.ConnectorConfig
import dev.ollin.core.limits.LimitSpec
import dev.ollin.core.limits.LimitsConfig
import dev.ollin.core.limits.nextReset
import dev.ollin.core.model.Connection
import dev.ollin.core.model.MetricSource
import dev.ollin.core.model.UsageLevel
import dev.ollin.core.model.usagePercent
import java.time.Instant

/** One card on the dashboard: one limit of one connection. */
data class UsageItem(
    val connection: Connection,
    val connector: ConnectorConfig,
    val limit: LimitSpec,
    /** Current value, null until a connector has reported one (or when the API has none). */
    val value: Double?,
    val source: MetricSource,
    val nextReset: Instant?,
) {
    val percent: Double? get() = usagePercent(value, limit.limit)
    val level: UsageLevel get() = UsageLevel.of(percent)
}

/** Latest known value of a metric. Filled by connectors in Phase 3. */
data class MetricValue(
    val value: Double?,
    val source: MetricSource,
    val lastActivity: Instant? = null,
    val expiresAt: Instant? = null,
    /** Creation time of the resource on the service (not of the Ollin connection). */
    val createdAt: Instant? = null,
)

/**
 * Builds the dashboard from connections + config + known values. Sorted closest-to-limit first,
 * then by nearest reset; items without a percentage come last.
 */
fun buildUsageItems(
    connections: List<Connection>,
    config: LimitsConfig,
    now: Instant,
    values: Map<Pair<Long, String>, MetricValue> = emptyMap(),
): List<UsageItem> =
    connections
        .flatMap { connection ->
            val connector = config.connector(connection.connectorId) ?: return@flatMap emptyList()
            connector.limits.map { limit ->
                val known = values[connection.id to limit.key]
                UsageItem(
                    connection = connection,
                    connector = connector,
                    limit = limit,
                    value = known?.value,
                    source = if (known?.value != null) known.source else limit.source,
                    nextReset =
                        limit.reset.nextReset(
                            now = now,
                            lastActivity = known?.lastActivity,
                            expiresAt = known?.expiresAt,
                            createdAt = known?.createdAt,
                        ),
                )
            }
        }.sortedWith(
            compareByDescending<UsageItem> { it.percent ?: -1.0 }
                .thenBy { it.nextReset ?: Instant.MAX },
        )

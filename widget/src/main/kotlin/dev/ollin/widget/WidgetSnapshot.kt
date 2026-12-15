package dev.ollin.widget

import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.data.usage.MetricsRepository
import dev.ollin.core.data.usage.UsageItem
import dev.ollin.core.data.usage.buildUsageItems
import dev.ollin.core.limits.LocalizedText
import dev.ollin.core.model.Category
import dev.ollin.core.model.UsageLevel
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

/** One widget line: nickname and category label only, never a service name. */
data class WidgetRow(
    val key: String,
    val nickname: String,
    val category: Category,
    val metric: LocalizedText,
    val percent: Int?,
    val nextReset: Instant?,
    val level: UsageLevel,
)

data class WidgetSnapshot(
    val rows: List<WidgetRow>,
    val hasConnections: Boolean,
    val hasError: Boolean,
    val now: Instant,
    val zone: ZoneId,
    /** Resolved outside composition (lint: no non-observable locale reads in composables). */
    val locale: Locale = Locale.ENGLISH,
)

/** Picks what the widget shows: items with a percentage or a countdown, closest to the limit first. */
fun widgetRows(items: List<UsageItem>, max: Int): List<WidgetRow> =
    items
        .filter { it.percent != null || it.nextReset != null }
        .take(max)
        .map {
            WidgetRow(
                key = "${it.connection.id}/${it.limit.key}",
                nickname = it.connection.nickname,
                category = it.connector.category,
                metric = it.limit.label,
                percent = it.percent?.toInt(),
                nextReset = it.nextReset,
                level = it.level,
            )
        }

class WidgetSnapshotLoader
    @Inject
    constructor(
        private val connections: ConnectionRepository,
        private val limits: LimitsRepository,
        private val metrics: MetricsRepository,
        private val settings: SettingsRepository,
        private val clock: Clock,
    ) {
        suspend fun load(locale: Locale): WidgetSnapshot {
            val now = clock.instant()
            val list = connections.connections.first()
            val items = buildUsageItems(list, limits.config.first(), now, metrics.values.first())
            return WidgetSnapshot(
                rows = widgetRows(items, MAX_ROWS),
                hasConnections = list.isNotEmpty(),
                hasError = list.any { it.lastError != null },
                now = now,
                zone = settings.settings.first().zone,
                locale = locale,
            )
        }

        companion object {
            const val MAX_ROWS = 6
        }
    }

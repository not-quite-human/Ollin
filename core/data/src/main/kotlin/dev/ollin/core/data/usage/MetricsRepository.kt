package dev.ollin.core.data.usage

import dev.ollin.core.database.MetricDao
import dev.ollin.core.database.MetricEntity
import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.MetricReading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Room cache of the last readings; the dashboard reads only from here (single source of truth). */
@Singleton
class MetricsRepository
    @Inject
    constructor(
        private val dao: MetricDao,
    ) {
        val values: Flow<Map<Pair<Long, String>, MetricValue>> =
            dao.observeAll().map { rows -> rows.associate { (it.connectionId to it.key) to it.toValue() } }

        suspend fun replace(connectionId: Long, readings: List<MetricReading>, fetchedAt: Instant) =
            dao.replace(connectionId, readings.map { it.toEntity(connectionId, fetchedAt) })

        private fun MetricEntity.toValue() =
            MetricValue(
                value = value,
                source = runCatching { MetricSource.valueOf(source) }.getOrDefault(MetricSource.UNKNOWN),
                lastActivity = lastActivity?.let(Instant::ofEpochMilli),
                expiresAt = expiresAt?.let(Instant::ofEpochMilli),
                createdAt = createdAt?.let(Instant::ofEpochMilli),
                resourceLabel = resourceLabel,
                resetAt = resetAt?.let(Instant::ofEpochMilli),
            )

        private fun MetricReading.toEntity(connectionId: Long, fetchedAt: Instant) =
            MetricEntity(
                connectionId = connectionId,
                key = key,
                value = value,
                source = source.name,
                resourceLabel = resourceLabel,
                lastActivity = lastActivity?.toEpochMilli(),
                expiresAt = expiresAt?.toEpochMilli(),
                createdAt = createdAt?.toEpochMilli(),
                resetAt = resetAt?.toEpochMilli(),
                fetchedAt = fetchedAt.toEpochMilli(),
            )
    }

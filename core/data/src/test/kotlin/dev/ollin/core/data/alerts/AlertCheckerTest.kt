package dev.ollin.core.data.alerts

import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.data.usage.MetricsRepository
import dev.ollin.core.database.MetricDao
import dev.ollin.core.database.MetricEntity
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.Contrast
import dev.ollin.core.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlertCheckerTest {
    private val now = Instant.parse("2026-12-15T05:00:00Z")
    private val config = LimitsParser.parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText()).getOrThrow()
    private val rows = MutableStateFlow(listOf(metric(85_000.0)))
    private val settings = MutableStateFlow(UserSettings(alerts = true))
    private val log = MemoryLog()
    private val notifier = RecordingNotifier()

    private fun metric(value: Double) =
        MetricEntity(1, "requests", value, "API", null, null, null, null, null, now.toEpochMilli())

    private val checker =
        AlertChecker(
            connections = OneConnection(Connection(1, ConnectorId("serverless.cf-workers"), "API'm", now)),
            limits =
                object : LimitsRepository {
                    override val config = flowOf(this@AlertCheckerTest.config)
                },
            metrics = MetricsRepository(RowsDao(rows)),
            settings = SettingsStub(settings),
            log = log,
            notifier = notifier,
            clock = Clock.fixed(now, ZoneOffset.UTC),
        )

    @Test
    fun notifiesOnceWhileTheConditionHolds() =
        runTest {
            checker.onRefreshed()
            checker.onRefreshed()
            assertEquals(listOf(AlertKind.USAGE_WARNING), notifier.sent.map { it.kind })
        }

    @Test
    fun escalationAndRecurrenceNotifyAgain() =
        runTest {
            checker.onRefreshed()
            rows.value = listOf(metric(97_000.0))
            checker.onRefreshed()
            rows.value = listOf(metric(10.0))
            checker.onRefreshed()
            rows.value = listOf(metric(85_000.0))
            checker.onRefreshed()
            assertEquals(
                listOf(AlertKind.USAGE_WARNING, AlertKind.USAGE_CRITICAL, AlertKind.USAGE_WARNING),
                notifier.sent.map { it.kind },
            )
        }

    @Test
    fun nothingIsSentOrMarkedWhenAlertsAreOff() =
        runTest {
            settings.value = UserSettings(alerts = false)
            checker.onRefreshed()
            assertTrue(notifier.sent.isEmpty())
            assertTrue(log.keys.isEmpty())
            settings.value = UserSettings(alerts = true)
            checker.onRefreshed()
            assertEquals(1, notifier.sent.size)
        }
}

private class RecordingNotifier : AlertNotifier {
    val sent = mutableListOf<Alert>()

    override fun canNotify() = true

    override fun notify(alert: Alert, zone: ZoneId) {
        sent += alert
    }
}

private class MemoryLog : AlertLog {
    var keys = emptySet<String>()

    override suspend fun shown() = keys

    override suspend fun replace(keys: Set<String>) {
        this.keys = keys
    }

    override suspend fun clear() {
        keys = emptySet()
    }
}

private class RowsDao(private val rows: MutableStateFlow<List<MetricEntity>>) : MetricDao {
    override fun observeAll() = rows

    override suspend fun deleteFor(connectionId: Long) = Unit

    override suspend fun upsert(metrics: List<MetricEntity>) = Unit
}

private class OneConnection(connection: Connection) : ConnectionRepository {
    override val connections = flowOf(listOf(connection))

    override fun connection(id: Long) = connections.map { it.firstOrNull() }

    override suspend fun add(connectorId: ConnectorId, nickname: String) = error("unused")

    override suspend fun rename(id: Long, nickname: String) = error("unused")

    override suspend fun delete(id: Long) = error("unused")

    override fun setupProgress(connectorId: ConnectorId) = flowOf(emptyMap<String, Boolean>())

    override suspend fun setStepDone(connectorId: ConnectorId, stepId: String, done: Boolean) = error("unused")
}

private class SettingsStub(override val settings: MutableStateFlow<UserSettings>) : SettingsRepository {
    override suspend fun setZone(zone: ZoneId) = Unit

    override suspend fun setRefreshHours(hours: Int) = Unit

    override suspend fun setDynamicColor(enabled: Boolean) = Unit

    override suspend fun setContrast(contrast: Contrast) = Unit

    override suspend fun setBiometricLock(enabled: Boolean) = Unit

    override suspend fun setAlerts(enabled: Boolean) = Unit

    override suspend fun setLimitsUrl(url: String?) = Unit

    override suspend fun clear() = Unit
}

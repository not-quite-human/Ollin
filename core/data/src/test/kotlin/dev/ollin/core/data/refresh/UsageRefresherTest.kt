package dev.ollin.core.data.refresh

import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.connector.ConnectorRegistry
import dev.ollin.core.data.usage.MetricsRepository
import dev.ollin.core.database.ConnectionDao
import dev.ollin.core.database.ConnectionEntity
import dev.ollin.core.database.MetricDao
import dev.ollin.core.database.MetricEntity
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.MetricReading
import dev.ollin.core.security.CredentialStore
import dev.ollin.core.security.Credentials
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UsageRefresherTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val ok = ConnectorId("test.ok")
    private val failing = ConnectorId("test.failing")
    private val noSecret = ConnectorId("test.no-secret")

    private val connectionList =
        listOf(
            Connection(1, ok, "one", now),
            Connection(2, failing, "two", now),
            Connection(3, noSecret, "three", now),
        )

    private val metricRows = MutableStateFlow<List<MetricEntity>>(emptyList())
    private val refreshResults = mutableMapOf<Long, Pair<Long?, String?>>()

    private val connector =
        object : Connector {
            override val ids = setOf(ok, failing, noSecret)

            override suspend fun validate(id: ConnectorId, credentials: Credentials) = Result.success(AccountInfo(null))

            override suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>> =
                if (id == failing) {
                    Result.failure(ConnectorError.RateLimited(60))
                } else {
                    Result.success(listOf(MetricReading("requests", 42.0, MetricSource.API)))
                }
        }

    private var listenerCalls = 0
    private val listener =
        object : RefreshListener {
            override suspend fun onRefreshed() {
                listenerCalls++
                error("listener failures must not break the refresh")
            }
        }

    private val refresher =
        UsageRefresher(
            connections = FakeConnections(connectionList),
            connectionDao = FakeConnectionDao(refreshResults),
            credentials = FakeCredentials(setOf(1L, 2L)),
            registry = ConnectorRegistry(setOf(connector)),
            metrics = MetricsRepository(FakeMetricDao(metricRows)),
            clock = Clock.fixed(now, ZoneOffset.UTC),
            listeners = setOf(listener),
        )

    @Test
    fun successStoresReadingsAndClearsError() =
        runTest {
            val summary = refresher.refreshAll()
            assertEquals(1, summary.refreshed)
            val row = metricRows.value.single()
            assertEquals(1L, row.connectionId)
            assertEquals(42.0, row.value)
            assertEquals(now.toEpochMilli() to null, refreshResults[1])
            assertEquals(1, listenerCalls)
        }

    @Test
    fun failureKeepsOldReadingsAndStoresTypedCode() =
        runTest {
            val summary = refresher.refreshAll()
            assertEquals(1, summary.failed)
            assertTrue(summary.rateLimited)
            assertEquals(null to "rate-limited", refreshResults[2])
        }

    @Test
    fun missingCredentialsAreFlaggedWithoutCallingTheService() =
        runTest {
            refresher.refreshAll()
            assertEquals(null to UsageRefresher.NO_CREDENTIALS, refreshResults[3])
            assertNull(metricRows.value.firstOrNull { it.connectionId == 3L })
        }
}

private class FakeConnections(list: List<Connection>) : ConnectionRepository {
    override val connections: Flow<List<Connection>> = flowOf(list)

    override fun connection(id: Long) = connections.map { all -> all.firstOrNull { it.id == id } }

    override suspend fun add(connectorId: ConnectorId, nickname: String) = error("unused")

    override suspend fun rename(id: Long, nickname: String) = error("unused")

    override suspend fun delete(id: Long) = error("unused")

    override fun setupProgress(connectorId: ConnectorId) = flowOf(emptyMap<String, Boolean>())

    override suspend fun setStepDone(connectorId: ConnectorId, stepId: String, done: Boolean) = error("unused")
}

private class FakeConnectionDao(private val results: MutableMap<Long, Pair<Long?, String?>>) : ConnectionDao {
    override fun observeAll() = flowOf(emptyList<ConnectionEntity>())

    override fun observe(id: Long) = flowOf<ConnectionEntity?>(null)

    override suspend fun insert(connection: ConnectionEntity) = error("unused")

    override suspend fun rename(id: Long, nickname: String) = error("unused")

    override suspend fun delete(id: Long) = error("unused")

    override suspend fun setRefreshResult(id: Long, at: Long, error: String?) {
        results[id] = at to error
    }

    override suspend fun setError(id: Long, error: String?) {
        results[id] = results[id]?.first to error
    }
}

private class FakeMetricDao(private val rows: MutableStateFlow<List<MetricEntity>>) : MetricDao {
    override fun observeAll() = rows

    override suspend fun deleteFor(connectionId: Long) {
        rows.value = rows.value.filterNot { it.connectionId == connectionId }
    }

    override suspend fun upsert(metrics: List<MetricEntity>) {
        rows.value = rows.value + metrics
    }
}

private class FakeCredentials(private val saved: Set<Long>) : CredentialStore {
    override suspend fun save(connectionId: Long, credentials: Credentials) = error("unused")

    override suspend fun load(connectionId: Long) = if (connectionId in saved) Credentials(mapOf("apiKey" to "test-token-0000")) else null

    override fun hasCredentials(connectionId: Long) = flowOf(connectionId in saved)

    override suspend fun delete(connectionId: Long) = Unit

    override suspend fun wipe() = Unit
}

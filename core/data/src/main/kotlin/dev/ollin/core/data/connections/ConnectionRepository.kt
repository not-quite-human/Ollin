package dev.ollin.core.data.connections

import dev.ollin.core.database.ConnectionDao
import dev.ollin.core.database.ConnectionEntity
import dev.ollin.core.database.MetricDao
import dev.ollin.core.database.SetupProgressDao
import dev.ollin.core.database.SetupProgressEntity
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.security.CredentialStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

interface ConnectionRepository {
    val connections: Flow<List<Connection>>

    fun connection(id: Long): Flow<Connection?>

    suspend fun add(connectorId: ConnectorId, nickname: String): Long

    suspend fun rename(id: Long, nickname: String)

    suspend fun delete(id: Long)

    fun setupProgress(connectorId: ConnectorId): Flow<Map<String, Boolean>>

    suspend fun setStepDone(connectorId: ConnectorId, stepId: String, done: Boolean)
}

@Singleton
class RoomConnectionRepository
    @Inject
    constructor(
        private val connectionDao: ConnectionDao,
        private val setupDao: SetupProgressDao,
        private val clock: Clock,
        private val metricDao: MetricDao,
        private val credentials: CredentialStore,
    ) : ConnectionRepository {
        override val connections: Flow<List<Connection>> = connectionDao.observeAll().map { list -> list.map { it.toModel() } }

        override fun connection(id: Long): Flow<Connection?> = connectionDao.observe(id).map { it?.toModel() }

        override suspend fun add(connectorId: ConnectorId, nickname: String): Long {
            val name = nickname.trim()
            require(name.isNotEmpty()) { "Nickname is required" }
            return connectionDao.insert(ConnectionEntity(connectorId = connectorId.value, nickname = name, createdAt = clock.millis()))
        }

        override suspend fun rename(id: Long, nickname: String) {
            val name = nickname.trim()
            require(name.isNotEmpty()) { "Nickname is required" }
            connectionDao.rename(id, name)
        }

        /** Removes the connection with its cached readings and its encrypted credentials. */
        override suspend fun delete(id: Long) {
            credentials.delete(id)
            metricDao.deleteFor(id)
            connectionDao.delete(id)
        }

        override fun setupProgress(connectorId: ConnectorId): Flow<Map<String, Boolean>> =
            setupDao.observe(connectorId.value).map { rows -> rows.associate { it.stepId to it.done } }

        override suspend fun setStepDone(connectorId: ConnectorId, stepId: String, done: Boolean) =
            setupDao.upsert(SetupProgressEntity(connectorId.value, stepId, done))

        private fun ConnectionEntity.toModel() =
            Connection(
                id = id,
                connectorId = ConnectorId(connectorId),
                nickname = nickname,
                createdAt = Instant.ofEpochMilli(createdAt),
                lastRefreshAt = lastRefreshAt?.let(Instant::ofEpochMilli),
                lastError = lastError,
            )
    }

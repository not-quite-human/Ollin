package dev.ollin.core.data.refresh

import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.connector.ConnectorRegistry
import dev.ollin.core.data.usage.MetricsRepository
import dev.ollin.core.database.ConnectionDao
import dev.ollin.core.model.Connection
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.code
import dev.ollin.core.security.CredentialStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of one refresh pass; [rateLimited] tells the worker to back off instead of failing. */
data class RefreshSummary(val refreshed: Int, val failed: Int, val rateLimited: Boolean)

/**
 * Reads usage for every connection and caches it. Read-only, never billable (security rules).
 * A failure is stored on the connection and the previous readings stay visible.
 */
@Singleton
class UsageRefresher
    @Inject
    constructor(
        private val connections: ConnectionRepository,
        private val connectionDao: ConnectionDao,
        private val credentials: CredentialStore,
        private val registry: ConnectorRegistry,
        private val metrics: MetricsRepository,
        private val clock: Clock,
        private val listeners: Set<@JvmSuppressWildcards RefreshListener>,
    ) {
        private val mutex = Mutex()

        suspend fun refreshAll(): RefreshSummary =
            mutex.withLock {
                val outcomes = connections.connections.first().map { refresh(it) }
                // A failing listener (e.g. no notification permission) must not fail the refresh.
                listeners.forEach { runCatching { it.onRefreshed() } }
                RefreshSummary(
                    refreshed = outcomes.count { it == Outcome.Refreshed },
                    failed = outcomes.count { it is Outcome.Failed },
                    rateLimited = outcomes.any { it is Outcome.Failed && it.error is ConnectorError.RateLimited },
                )
            }

        private sealed interface Outcome {
            data object Refreshed : Outcome

            /** No connector or no credentials: nothing to read. */
            data object Skipped : Outcome

            data class Failed(val error: ConnectorError) : Outcome
        }

        private suspend fun refresh(connection: Connection): Outcome {
            val connector = registry.find(connection.connectorId) ?: return Outcome.Skipped
            val secret = credentials.load(connection.id)
            if (secret == null) {
                connectionDao.setError(connection.id, NO_CREDENTIALS)
                return Outcome.Skipped
            }
            val now = clock.instant()
            return connector.fetchUsage(connection.connectorId, secret, now).fold(
                onSuccess = { readings ->
                    metrics.replace(connection.id, readings, now)
                    connectionDao.setRefreshResult(connection.id, now.toEpochMilli(), null)
                    Outcome.Refreshed
                },
                onFailure = { throwable ->
                    val error = throwable as? ConnectorError ?: ConnectorError.Unexpected("unexpected")
                    connectionDao.setError(connection.id, error.code)
                    Outcome.Failed(error)
                },
            )
        }

        companion object {
            /** Stored as `lastError` when a connection has no saved credentials yet. */
            const val NO_CREDENTIALS = "no-credentials"
        }
    }

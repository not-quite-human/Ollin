package dev.ollin.core.data.connector

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.security.Credentials

/** What a successful credential check tells us. Never contains the secret itself. */
data class AccountInfo(val label: String?)

/** Typed failures with actionable messages in the UI (brief §9). */
sealed class ConnectorError(message: String) : Exception(message) {
    class AuthExpired : ConnectorError("auth")

    class RateLimited(val retryAfterSeconds: Long?) : ConnectorError("rate-limited")

    class NotFound : ConnectorError("not-found")

    class ServiceDown(val status: Int) : ConnectorError("service-down")

    class Network(cause: Throwable?) : ConnectorError("network") {
        init {
            cause?.let(::initCause)
        }
    }

    class NotAvailable : ConnectorError("not-available")

    class Unexpected(detail: String) : ConnectorError(detail)
}

/**
 * One integration. Implementations live in `:connector:*` and are bound into a `Set<Connector>`
 * with Hilt multibindings, so adding one never touches core code.
 */
interface Connector {
    /** limits.json ids this implementation serves (one service API can back several categories). */
    val ids: Set<ConnectorId>

    /** Cheap, read-only call made only when the user taps Test. */
    suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo>
}

/** Looks up the connector for a config id. */
class ConnectorRegistry(private val connectors: Set<Connector>) {
    fun find(id: ConnectorId): Connector? = connectors.firstOrNull { id in it.ids }

    suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
        find(id)?.validate(id, credentials) ?: Result.failure(ConnectorError.NotAvailable())
}

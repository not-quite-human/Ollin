package dev.ollin.core.network

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import dev.ollin.core.security.Credentials
import java.time.Instant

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

    /** Read-only usage for every limit key of [id] the API can report. Never billable. */
    suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>>
}

/**
 * One value for one limit key of a connection. Per-resource limits report the resource closest
 * to its limit, named in [resourceLabel].
 */
data class MetricReading(
    val key: String,
    val value: Double?,
    val source: MetricSource,
    val resourceLabel: String? = null,
    val lastActivity: Instant? = null,
    val expiresAt: Instant? = null,
    val createdAt: Instant? = null,
    /** Overrides the config's reset (e.g. a billing period end reported by the API). */
    val resetAt: Instant? = null,
)

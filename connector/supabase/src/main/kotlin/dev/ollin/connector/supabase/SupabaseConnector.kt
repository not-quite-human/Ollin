package dev.ollin.connector.supabase

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.MetricReading
import dev.ollin.core.network.connectorCall
import dev.ollin.core.network.required
import dev.ollin.core.security.Credentials
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import kotlinx.serialization.Serializable
import java.time.Instant
import javax.inject.Inject

/**
 * Management API (`https://api.supabase.com`, PLAN Q7). Reports the active project count.
 * Database size has no free-plan endpoint and the API exposes no last-activity time (PLAN Q8),
 * so neither is reported.
 */
class SupabaseConnector
    @Inject
    constructor(
        private val client: HttpClient,
    ) : Connector {
        override val ids: Set<ConnectorId> = setOf(POSTGRES)

        override suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
            connectorCall { projects(credentials).let { AccountInfo(label = null) } }

        override suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>> {
            if (id != POSTGRES) return Result.failure(ConnectorError.NotAvailable())
            return connectorCall {
                val active = projects(credentials).count { it.status !in NOT_ACTIVE }
                listOf(MetricReading("active-projects", active.toDouble(), MetricSource.API))
            }
        }

        private suspend fun projects(credentials: Credentials): List<Project> =
            client
                .get("$BASE/v1/projects") {
                    bearerAuth(credentials.required(ACCESS_TOKEN))
                }.body()

        companion object {
            val POSTGRES = ConnectorId("postgres.supabase")
            const val ACCESS_TOKEN = "accessToken"
            internal const val BASE = "https://api.supabase.com"

            /** Statuses that do not count toward the active-project limit. */
            internal val NOT_ACTIVE = setOf("INACTIVE", "PAUSING", "GOING_DOWN", "REMOVED")
        }
    }

@Serializable
internal data class Project(
    val ref: String? = null,
    val name: String,
    val status: String,
)

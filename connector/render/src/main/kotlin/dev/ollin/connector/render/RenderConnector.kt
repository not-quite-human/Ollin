package dev.ollin.connector.render

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ActionOutcome
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.MetricReading
import dev.ollin.core.network.ServiceResource
import dev.ollin.core.network.connectorCall
import dev.ollin.core.network.parseInstant
import dev.ollin.core.network.required
import dev.ollin.core.security.Credentials
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Web services: the API has no instance-hour counter (PLAN D3), so only the credential check runs.
 * Free Postgres: `expiresAt` is reported for free databases; the soonest one is shown.
 */
class RenderConnector
    @Inject
    constructor(
        private val client: HttpClient,
    ) : Connector {
        override val ids: Set<ConnectorId> = setOf(WEB_SERVICE, POSTGRES)

        override suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
            connectorCall {
                if (id == POSTGRES) postgres(credentials) else services(credentials, 1)
                AccountInfo(label = null)
            }

        override suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>> =
            when (id) {
                POSTGRES -> connectorCall { listOfNotNull(expiry(credentials, now)) }
                WEB_SERVICE -> Result.success(emptyList())
                else -> Result.failure(ConnectorError.NotAvailable())
            }

        override suspend fun resources(id: ConnectorId, credentials: Credentials): Result<List<ServiceResource>> =
            if (id != WEB_SERVICE) {
                Result.success(emptyList())
            } else {
                connectorCall {
                    services(credentials, PAGE_LIMIT)
                        .mapNotNull { it.service }
                        .filter { it.type == WEB_SERVICE_TYPE }
                        .map { service ->
                            val actions =
                                if (service.suspended == SUSPENDED) {
                                    listOf(ActionKind.RESUME)
                                } else {
                                    listOf(ActionKind.REDEPLOY, ActionKind.SUSPEND)
                                }
                            ServiceResource(service.id, service.name, actions)
                        }
                }
            }

        override suspend fun perform(
            id: ConnectorId,
            credentials: Credentials,
            resourceId: String,
            action: ActionKind,
        ): Result<ActionOutcome> {
            if (id != WEB_SERVICE) return Result.failure(ConnectorError.NotAvailable())
            val path = "$BASE/services/${resourceId.encodeURLPathPart()}"
            return connectorCall {
                val key = credentials.required(API_KEY)
                when (action) {
                    ActionKind.REDEPLOY -> {
                        client.post("$path/deploys") {
                            bearerAuth(key)
                            contentType(ContentType.Application.Json)
                            setBody(DeployRequest(clearCache = "do_not_clear"))
                        }
                    }

                    ActionKind.SUSPEND -> {
                        client.post("$path/suspend") { bearerAuth(key) }
                    }

                    ActionKind.RESUME -> {
                        client.post("$path/resume") { bearerAuth(key) }
                    }

                    else -> {
                        throw ConnectorError.NotAvailable()
                    }
                }
                ActionOutcome.DONE
            }
        }

        private suspend fun expiry(credentials: Credentials, now: Instant): MetricReading? {
            val soonest =
                postgres(credentials)
                    .filter { it.plan == FREE_PLAN }
                    .mapNotNull { db -> parseInstant(db.expiresAt)?.let { db to it } }
                    .minByOrNull { it.second }
                    ?: return null
            val (db, expiresAt) = soonest
            val createdAt = parseInstant(db.createdAt)
            val ageDays = createdAt?.let { Duration.between(it, now).toHours() / HOURS_PER_DAY }
            return MetricReading(
                key = "expiry",
                value = ageDays?.coerceAtLeast(0.0),
                source = MetricSource.API,
                resourceLabel = db.name,
                expiresAt = expiresAt,
                createdAt = createdAt,
            )
        }

        private suspend fun services(credentials: Credentials, limit: Int): List<ServiceWithCursor> =
            client
                .get("$BASE/services") {
                    bearerAuth(credentials.required(API_KEY))
                    parameter("limit", limit)
                }.body()

        private suspend fun postgres(credentials: Credentials): List<Postgres> =
            client
                .get("$BASE/postgres") {
                    bearerAuth(credentials.required(API_KEY))
                    parameter("limit", PAGE_LIMIT)
                }.body<List<PostgresWithCursor>>()
                .map { it.postgres }

        companion object {
            val WEB_SERVICE = ConnectorId("web-service.render")
            val POSTGRES = ConnectorId("postgres.render")
            const val API_KEY = "apiKey"
            internal const val BASE = "https://api.render.com/v1"
            private const val FREE_PLAN = "free"
            private const val WEB_SERVICE_TYPE = "web_service"
            private const val SUSPENDED = "suspended"
            private const val PAGE_LIMIT = 100
            private const val HOURS_PER_DAY = 24.0
        }
    }

@Serializable
internal data class ServiceWithCursor(val service: Service? = null, val cursor: String? = null)

@Serializable
internal data class Service(
    val id: String,
    val name: String,
    val type: String? = null,
    val suspended: String? = null,
)

@Serializable
internal data class DeployRequest(val clearCache: String)

@Serializable
internal data class PostgresWithCursor(val postgres: Postgres, val cursor: String? = null)

@Serializable
internal data class Postgres(
    val id: String,
    val name: String,
    val plan: String? = null,
    val createdAt: String? = null,
    val expiresAt: String? = null,
)

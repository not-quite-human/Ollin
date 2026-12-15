package dev.ollin.connector.neon

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.MetricReading
import dev.ollin.core.network.connectorCall
import dev.ollin.core.network.parseInstant
import dev.ollin.core.network.required
import dev.ollin.core.security.Credentials
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import javax.inject.Inject

/**
 * Project count from `GET /projects`. Compute comes from `compute_time_seconds` of
 * `GET /projects/{id}`: CPU seconds with lag, not CU-hours, so it is an estimate (PLAN Q6).
 * Storage has no non-deprecated source on the free plan and is not reported.
 */
class NeonConnector
    @Inject
    constructor(
        private val client: HttpClient,
    ) : Connector {
        override val ids: Set<ConnectorId> = setOf(POSTGRES)

        override suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
            connectorCall { projects(credentials, limit = 1).let { AccountInfo(label = null) } }

        override suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>> {
            if (id != POSTGRES) return Result.failure(ConnectorError.NotAvailable())
            return connectorCall {
                val projects = projects(credentials, limit = MAX_PROJECTS)
                // The compute limit is per project: report the project closest to it.
                val busiest =
                    projects
                        .take(MAX_DETAIL_CALLS)
                        .map { project(credentials, it.id) }
                        .maxByOrNull { it.computeTimeSeconds }
                listOfNotNull(
                    MetricReading("projects", projects.size.toDouble(), MetricSource.API),
                    busiest?.let {
                        MetricReading(
                            key = "compute",
                            value = it.computeTimeSeconds / SECONDS_PER_HOUR,
                            source = MetricSource.LOCAL_ESTIMATE,
                            resourceLabel = it.name,
                            resetAt = parseInstant(it.consumptionPeriodEnd),
                        )
                    },
                )
            }
        }

        private suspend fun projects(credentials: Credentials, limit: Int): List<ProjectListItem> =
            client
                .get("$BASE/projects") {
                    bearerAuth(credentials.required(API_KEY))
                    parameter("limit", limit)
                }.body<ProjectsResponse>()
                .projects

        private suspend fun project(credentials: Credentials, id: String): Project =
            client
                .get("$BASE/projects/${id.encodeURLPathPart()}") {
                    bearerAuth(credentials.required(API_KEY))
                }.body<ProjectResponse>()
                .project

        companion object {
            val POSTGRES = ConnectorId("postgres.neon")
            const val API_KEY = "apiKey"
            internal const val BASE = "https://console.neon.tech/api/v2"
            private const val MAX_PROJECTS = 400
            private const val MAX_DETAIL_CALLS = 20
            private const val SECONDS_PER_HOUR = 3600.0
        }
    }

@Serializable
internal data class ProjectsResponse(val projects: List<ProjectListItem> = emptyList())

@Serializable
internal data class ProjectListItem(val id: String, val name: String)

@Serializable
internal data class ProjectResponse(val project: Project)

@Serializable
internal data class Project(
    val id: String,
    val name: String,
    @SerialName("compute_time_seconds") val computeTimeSeconds: Double = 0.0,
    @SerialName("consumption_period_end") val consumptionPeriodEnd: String? = null,
)

package dev.ollin.connector.cloudflare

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
import dev.ollin.core.network.startOfUtcDay
import dev.ollin.core.network.startOfUtcMonth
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
import java.time.Instant
import javax.inject.Inject

/**
 * Static hosting builds/projects (v4 REST) and serverless requests (GraphQL Analytics).
 * The AI category has no documented usage API (PLAN Q4), so it reports nothing.
 */
class CloudflareConnector
    @Inject
    constructor(
        private val client: HttpClient,
    ) : Connector {
        override val ids: Set<ConnectorId> = setOf(PAGES, WORKERS, WORKERS_AI)

        override suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
            when (id) {
                PAGES -> connectorCall { projects(credentials).let { AccountInfo(label = null) } }
                WORKERS -> connectorCall { requestsSince(credentials, Instant.now()).let { AccountInfo(label = null) } }
                else -> Result.failure(ConnectorError.NotAvailable())
            }

        override suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>> =
            when (id) {
                PAGES -> connectorCall { pagesUsage(credentials, now) }
                WORKERS -> connectorCall { listOf(MetricReading("requests", requestsSince(credentials, now), MetricSource.API)) }
                else -> Result.success(emptyList())
            }

        private suspend fun pagesUsage(credentials: Credentials, now: Instant): List<MetricReading> {
            val projects = projects(credentials)
            val monthStart = startOfUtcMonth(now)
            // No build counter exists (PLAN D2): count this month's deployments, shown as an estimate.
            val builds = projects.sumOf { deploymentsSince(credentials, it.name, monthStart) }
            return listOf(
                MetricReading("projects", projects.size.toDouble(), MetricSource.API),
                MetricReading("builds", builds.toDouble(), MetricSource.LOCAL_ESTIMATE),
            )
        }

        override suspend fun resources(id: ConnectorId, credentials: Credentials): Result<List<ServiceResource>> =
            if (id != PAGES) {
                Result.success(emptyList())
            } else {
                connectorCall {
                    projects(credentials).map { project ->
                        val canRedeploy = project.canonicalDeployment != null
                        ServiceResource(project.name, project.name, if (canRedeploy) listOf(ActionKind.REDEPLOY) else emptyList())
                    }
                }
            }

        /** Redeploy = retry the current production deployment. Needs the "Pages Write" permission. */
        override suspend fun perform(
            id: ConnectorId,
            credentials: Credentials,
            resourceId: String,
            action: ActionKind,
        ): Result<ActionOutcome> {
            if (id != PAGES || action != ActionKind.REDEPLOY) return Result.failure(ConnectorError.NotAvailable())
            return connectorCall {
                val account = credentials.required(ACCOUNT_ID).encodeURLPathPart()
                val projectPath = "$BASE/accounts/$account/pages/projects/${resourceId.encodeURLPathPart()}"
                val project: Envelope<PagesProject> = client.get(projectPath) { bearerAuth(credentials.required(TOKEN)) }.body()
                val deployment = project.successOrThrow().canonicalDeployment ?: throw ConnectorError.NotFound()
                val retried: Envelope<Deployment> =
                    client
                        .post("$projectPath/deployments/${deployment.id.encodeURLPathPart()}/retry") {
                            bearerAuth(credentials.required(TOKEN))
                        }.body()
                retried.successOrThrow()
                ActionOutcome.DONE
            }
        }

        private suspend fun projects(credentials: Credentials): List<PagesProject> {
            val account = credentials.required(ACCOUNT_ID).encodeURLPathPart()
            val response: Envelope<List<PagesProject>> =
                client
                    .get("$BASE/accounts/$account/pages/projects") {
                        bearerAuth(credentials.required(TOKEN))
                    }.body()
            return response.successOrThrow()
        }

        private suspend fun deploymentsSince(credentials: Credentials, project: String, since: Instant): Int {
            val account = credentials.required(ACCOUNT_ID).encodeURLPathPart()
            var count = 0
            var page = 1
            while (page <= MAX_PAGES) {
                val response: Envelope<List<Deployment>> =
                    client
                        .get("$BASE/accounts/$account/pages/projects/${project.encodeURLPathPart()}/deployments") {
                            bearerAuth(credentials.required(TOKEN))
                            parameter("page", page)
                            parameter("per_page", PER_PAGE)
                        }.body()
                val deployments = response.successOrThrow()
                count += deployments.count { d -> parseInstant(d.createdOn)?.let { !it.isBefore(since) } == true }
                // Ordering is not documented, so stop only when the pages run out.
                val totalPages = response.resultInfo?.totalPages ?: page
                if (deployments.isEmpty() || page >= totalPages) break
                page++
            }
            return count
        }

        private suspend fun requestsSince(credentials: Credentials, now: Instant): Double {
            val body =
                GraphQlRequest(
                    query = REQUESTS_QUERY,
                    variables =
                        RequestsVariables(
                            accountTag = credentials.required(ACCOUNT_ID),
                            start = startOfUtcDay(now).toString(),
                            end = now.toString(),
                        ),
                )
            val response: GraphQlResponse =
                client
                    .post("$BASE/graphql") {
                        bearerAuth(credentials.required(TOKEN))
                        contentType(ContentType.Application.Json)
                        setBody(body)
                    }.body()
            if (!response.errors.isNullOrEmpty()) throw ConnectorError.Unexpected("graphql")
            val accounts = response.data?.viewer?.accounts ?: throw ConnectorError.Unexpected("graphql")
            if (accounts.isEmpty()) throw ConnectorError.NotFound()
            return accounts.sumOf { a -> a.workersInvocationsAdaptive.sumOf { it.sum.requests } }
        }

        private fun <T> Envelope<T>.successOrThrow(): T {
            if (!success || result == null) {
                val authCodes = setOf(AUTH_ERROR, INVALID_TOKEN)
                throw if (errors.any { it.code in authCodes }) ConnectorError.AuthExpired() else ConnectorError.Unexpected("api")
            }
            return result
        }

        companion object {
            val PAGES = ConnectorId("static-hosting.cf-pages")
            val WORKERS = ConnectorId("serverless.cf-workers")
            val WORKERS_AI = ConnectorId("ai-api.cf-workers-ai")
            const val ACCOUNT_ID = "accountId"
            const val TOKEN = "apiToken"
            internal const val BASE = "https://api.cloudflare.com/client/v4"
            private const val PER_PAGE = 25
            private const val MAX_PAGES = 40
            private const val AUTH_ERROR = 10000
            private const val INVALID_TOKEN = 9109

            internal val REQUESTS_QUERY =
                """
                query Requests(${'$'}accountTag: string!, ${'$'}start: Time!, ${'$'}end: Time!) {
                  viewer {
                    accounts(filter: { accountTag: ${'$'}accountTag }) {
                      workersInvocationsAdaptive(limit: 10000, filter: { datetime_geq: ${'$'}start, datetime_leq: ${'$'}end }) {
                        sum { requests }
                      }
                    }
                  }
                }
                """.trimIndent()
        }
    }

package dev.ollin.connector.cloudflare

import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ActionOutcome
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.HttpClients
import dev.ollin.core.security.Credentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CloudflareConnectorTest {
    private val credentials = Credentials(mapOf("accountId" to "acc-0000", "apiToken" to "test-token-0000"))
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val requests = mutableListOf<HttpRequestData>()

    private fun fixture(name: String) = javaClass.getResource("/cloudflare/$name")!!.readText()

    private fun MockRequestHandleScope.json(name: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(fixture(name), status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun connector(status: HttpStatusCode = HttpStatusCode.OK) =
        CloudflareConnector(
            HttpClients.create(
                MockEngine { request ->
                    requests += request
                    val path = request.url.encodedPath
                    val page = request.url.parameters["page"]
                    when {
                        status != HttpStatusCode.OK -> json("auth-error.json", status)
                        path.endsWith("/graphql") -> json("graphql.json")
                        path.endsWith("/deployments/d1/retry") -> json("retry.json")
                        path.endsWith("/pages/projects/site-a") -> json("project-site-a.json")
                        path.endsWith("/site-a/deployments") -> json("deployments-a-$page.json")
                        path.endsWith("/site-b/deployments") -> json("deployments-b-$page.json")
                        path.endsWith("/pages/projects") -> json("projects.json")
                        else -> respond("", HttpStatusCode.NotFound)
                    }
                },
            ),
        )

    @Test
    fun pagesCountsProjectsAndThisMonthsDeploymentsAsEstimate() =
        runTest {
            val readings = connector().fetchUsage(CloudflareConnector.PAGES, credentials, now).getOrThrow().associateBy { it.key }
            assertEquals(2.0, readings.getValue("projects").value)
            assertEquals(MetricSource.API, readings.getValue("projects").source)
            // d1, d2 (Dec 1 00:00 counts) and d4; d3 is last month.
            assertEquals(3.0, readings.getValue("builds").value)
            assertEquals(MetricSource.LOCAL_ESTIMATE, readings.getValue("builds").source)
            assertTrue(requests.all { it.headers[HttpHeaders.Authorization] == "Bearer test-token-0000" })
            assertTrue(requests.all { it.url.protocol.name == "https" })
        }

    @Test
    fun workersSumsTodaysRequestsSinceUtcMidnight() =
        runTest {
            val readings = connector().fetchUsage(CloudflareConnector.WORKERS, credentials, now).getOrThrow()
            assertEquals(1300.0, readings.single().value)
            val body = (requests.single().body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
            assertTrue("2026-12-15T00:00:00Z" in body)
            assertTrue("acc-0000" in body)
        }

    @Test
    fun aiCategoryReportsNothing() =
        runTest {
            val readings = connector().fetchUsage(CloudflareConnector.WORKERS_AI, credentials, now).getOrThrow()
            assertTrue(readings.isEmpty())
            assertTrue(requests.isEmpty())
            assertIs<ConnectorError.NotAvailable>(connector().validate(CloudflareConnector.WORKERS_AI, credentials).exceptionOrNull())
        }

    @Test
    fun rejectedTokenIsAuthExpired() =
        runTest {
            val error = connector(HttpStatusCode.Forbidden).fetchUsage(CloudflareConnector.PAGES, credentials, now).exceptionOrNull()
            assertIs<ConnectorError.AuthExpired>(error)
        }

    @Test
    fun missingAccountIdIsAuthExpired() =
        runTest {
            val error =
                connector()
                    .validate(
                        CloudflareConnector.PAGES,
                        Credentials(mapOf("apiToken" to "test-token-0000")),
                    ).exceptionOrNull()
            assertIs<ConnectorError.AuthExpired>(error)
        }

    @Test
    fun onlyProjectsWithAProductionDeploymentOfferRedeploy() =
        runTest {
            val resources = connector().resources(CloudflareConnector.PAGES, credentials).getOrThrow().associateBy { it.id }
            assertEquals(listOf(ActionKind.REDEPLOY), resources.getValue("site-a").actions)
            assertTrue(resources.getValue("site-b").actions.isEmpty())
        }

    @Test
    fun redeployRetriesTheProductionDeployment() =
        runTest {
            val outcome = connector().perform(CloudflareConnector.PAGES, credentials, "site-a", ActionKind.REDEPLOY).getOrThrow()
            assertEquals(ActionOutcome.DONE, outcome)
            val post = requests.single { it.method == HttpMethod.Post }
            assertTrue(post.url.encodedPath.endsWith("/pages/projects/site-a/deployments/d1/retry"))
        }
}

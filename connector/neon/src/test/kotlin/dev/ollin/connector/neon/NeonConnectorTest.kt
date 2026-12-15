package dev.ollin.connector.neon

import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.HttpClients
import dev.ollin.core.security.Credentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NeonConnectorTest {
    private val credentials = Credentials(mapOf("apiKey" to "test-token-0000"))
    private val now = Instant.parse("2026-12-15T12:00:00Z")

    private fun connector(status: HttpStatusCode = HttpStatusCode.OK) =
        NeonConnector(
            HttpClients.create(
                MockEngine { request ->
                    check(request.headers[HttpHeaders.Authorization] == "Bearer test-token-0000")
                    val name = request.url.encodedPath.substringAfterLast('/')
                    val body = if (status == HttpStatusCode.OK) javaClass.getResource("/neon/$name.json")!!.readText() else "{}"
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                },
            ),
        )

    @Test
    fun reportsProjectCountAndBusiestProjectComputeAsEstimate() =
        runTest {
            val readings = connector().fetchUsage(NeonConnector.POSTGRES, credentials, now).getOrThrow().associateBy { it.key }
            assertEquals(2.0, readings.getValue("projects").value)
            val compute = readings.getValue("compute")
            assertEquals(10.0, compute.value)
            assertEquals("blog", compute.resourceLabel)
            assertEquals(MetricSource.LOCAL_ESTIMATE, compute.source)
            assertEquals(Instant.parse("2027-01-01T00:00:00Z"), compute.resetAt)
        }

    @Test
    fun badKeyIsAuthExpired() =
        runTest {
            assertIs<ConnectorError.AuthExpired>(
                connector(HttpStatusCode.Unauthorized).validate(NeonConnector.POSTGRES, credentials).exceptionOrNull(),
            )
        }
}

package dev.ollin.connector.render

import dev.ollin.core.model.MetricSource
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.HttpClients
import dev.ollin.core.security.Credentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RenderConnectorTest {
    private val credentials = Credentials(mapOf("apiKey" to "test-token-0000"))
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val requests = mutableListOf<HttpRequestData>()

    private fun connector(status: HttpStatusCode = HttpStatusCode.OK) =
        RenderConnector(
            HttpClients.create(
                MockEngine { request ->
                    requests += request
                    val name = request.url.encodedPath.substringAfterLast('/')
                    val body = if (status == HttpStatusCode.OK) javaClass.getResource("/render/$name.json")!!.readText() else "{}"
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                },
            ),
        )

    @Test
    fun postgresReportsSoonestFreeExpiryFromApi() =
        runTest {
            val reading = connector().fetchUsage(RenderConnector.POSTGRES, credentials, now).getOrThrow().single()
            assertEquals("expiry", reading.key)
            assertEquals("older-db", reading.resourceLabel)
            assertEquals(Instant.parse("2026-12-20T12:00:00Z"), reading.expiresAt)
            assertEquals(Instant.parse("2026-11-20T12:00:00Z"), reading.createdAt)
            assertEquals(25.0, reading.value)
            assertEquals(MetricSource.API, reading.source)
            assertEquals("Bearer test-token-0000", requests.single().headers[HttpHeaders.Authorization])
        }

    @Test
    fun webServiceHasNoUsageCallAndValidatesWithServicesList() =
        runTest {
            assertTrue(connector().fetchUsage(RenderConnector.WEB_SERVICE, credentials, now).getOrThrow().isEmpty())
            assertTrue(requests.isEmpty())
            assertTrue(connector().validate(RenderConnector.WEB_SERVICE, credentials).isSuccess)
            assertEquals("/v1/services", requests.single().url.encodedPath)
        }

    @Test
    fun badKeyIsAuthExpired() =
        runTest {
            val error = connector(HttpStatusCode.Unauthorized).validate(RenderConnector.POSTGRES, credentials).exceptionOrNull()
            assertIs<ConnectorError.AuthExpired>(error)
        }
}

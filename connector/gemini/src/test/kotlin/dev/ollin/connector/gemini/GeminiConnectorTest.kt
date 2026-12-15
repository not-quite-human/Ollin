package dev.ollin.connector.gemini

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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GeminiConnectorTest {
    private val credentials = Credentials(mapOf("apiKey" to "test-token-0000"))
    private val requests = mutableListOf<HttpRequestData>()

    private fun connector(status: HttpStatusCode = HttpStatusCode.OK) =
        GeminiConnector(
            HttpClients.create(
                MockEngine { request ->
                    requests += request
                    respond("""{"models":[{"name":"models/example"}]}""", status, headersOf(HttpHeaders.ContentType, "application/json"))
                },
            ),
        )

    @Test
    fun validateSendsKeyInHeaderNeverInUrl() =
        runTest {
            assertTrue(connector().validate(GeminiConnector.AI_API, credentials).isSuccess)
            val request = requests.single()
            assertEquals("test-token-0000", request.headers["x-goog-api-key"])
            assertFalse("test-token-0000" in request.url.toString())
            assertEquals("/v1beta/models", request.url.encodedPath)
        }

    @Test
    fun usageNeverCallsTheApi() =
        runTest {
            assertTrue(connector().fetchUsage(GeminiConnector.AI_API, credentials, Instant.EPOCH).getOrThrow().isEmpty())
            assertTrue(requests.isEmpty())
        }

    @Test
    fun rejectedKeyIsAuthExpired() =
        runTest {
            assertIs<ConnectorError.AuthExpired>(
                connector(HttpStatusCode.Forbidden).validate(GeminiConnector.AI_API, credentials).exceptionOrNull(),
            )
        }
}

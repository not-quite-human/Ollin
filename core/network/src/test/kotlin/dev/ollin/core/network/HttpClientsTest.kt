package dev.ollin.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HttpClientsTest {
    private val token = "test-token-0000"

    @Test
    fun redactDropsQueryAndUserInfo() {
        val url = Url("https://user:$token@dns.example.org/update?domains=home&token=$token")
        val text = redact(url)
        assertFalse(token in text)
        assertEquals("https://dns.example.org/update?…", text)
    }

    @Test
    fun loggerNeverSeesTokens() =
        runTest {
            val lines = mutableListOf<String>()
            val client = HttpClients.create(MockEngine { respond("OK") }, lines::add)
            client.get("https://dns.example.org/update?domains=home&token=$token") {
                header(HttpHeaders.Authorization, "Bearer $token")
                header("x-goog-api-key", token)
            }
            assertEquals(1, lines.size)
            assertTrue(lines.none { token in it })
        }

    @Test
    fun plainHttpIsRefused() =
        runTest {
            var sent = false
            val client =
                HttpClients.create(
                    MockEngine {
                        sent = true
                        respond("")
                    },
                )
            val result = connectorCall { client.get("http://api.example.org/") }
            assertTrue(result.isFailure)
            assertFalse(sent)
        }

    @Test
    fun statusCodesMapToTypedErrors() =
        runTest {
            suspend fun errorFor(status: HttpStatusCode): Throwable? {
                val client =
                    HttpClients.create(MockEngine { respond("", status, headersOf(HttpHeaders.RetryAfter, "30")) })
                return connectorCall { client.get("https://api.example.org/") }.exceptionOrNull()
            }
            assertIs<ConnectorError.AuthExpired>(errorFor(HttpStatusCode.Unauthorized))
            assertIs<ConnectorError.AuthExpired>(errorFor(HttpStatusCode.Forbidden))
            assertIs<ConnectorError.NotFound>(errorFor(HttpStatusCode.NotFound))
            val limited = assertIs<ConnectorError.RateLimited>(errorFor(HttpStatusCode.TooManyRequests))
            assertEquals(30L, limited.retryAfterSeconds)
            assertIs<ConnectorError.ServiceDown>(errorFor(HttpStatusCode.BadGateway))
        }
}

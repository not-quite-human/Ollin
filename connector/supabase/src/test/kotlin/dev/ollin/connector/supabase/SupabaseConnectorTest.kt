package dev.ollin.connector.supabase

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

class SupabaseConnectorTest {
    private val credentials = Credentials(mapOf("accessToken" to "test-token-0000"))
    private val requests = mutableListOf<HttpRequestData>()

    private fun connector(status: HttpStatusCode = HttpStatusCode.OK) =
        SupabaseConnector(
            HttpClients.create(
                MockEngine { request ->
                    requests += request
                    val body = if (status == HttpStatusCode.OK) javaClass.getResource("/supabase/projects.json")!!.readText() else "{}"
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                },
            ),
        )

    @Test
    fun countsProjectsThatAreNotPaused() =
        runTest {
            val reading = connector().fetchUsage(SupabaseConnector.POSTGRES, credentials, Instant.EPOCH).getOrThrow().single()
            assertEquals("active-projects", reading.key)
            assertEquals(2.0, reading.value)
            assertEquals(MetricSource.API, reading.source)
            val request = requests.single()
            assertEquals("https://api.supabase.com/v1/projects", request.url.toString())
            assertEquals("Bearer test-token-0000", request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun badTokenIsAuthExpired() =
        runTest {
            assertIs<ConnectorError.AuthExpired>(
                connector(HttpStatusCode.Unauthorized).validate(SupabaseConnector.POSTGRES, credentials).exceptionOrNull(),
            )
        }
}

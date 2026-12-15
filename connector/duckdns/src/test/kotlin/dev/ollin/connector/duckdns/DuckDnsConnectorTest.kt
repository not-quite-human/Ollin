package dev.ollin.connector.duckdns

import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ActionOutcome
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.HttpClients
import dev.ollin.core.security.Credentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DuckDnsConnectorTest {
    private val credentials = Credentials(mapOf("domain" to "myhome", "token" to "test-token-0000"))
    private val requests = mutableListOf<HttpRequestData>()
    private val logLines = mutableListOf<String>()

    private fun connector(reply: String) =
        DuckDnsConnector(
            HttpClients.create(
                MockEngine { request ->
                    requests += request
                    respond(reply)
                },
                logLines::add,
            ),
        )

    @Test
    fun updateReportsDoneOrNoChange() =
        runTest {
            val updated =
                connector(
                    "OK\n203.0.113.7\n\nUPDATED",
                ).perform(DuckDnsConnector.DYNAMIC_DNS, credentials, "myhome", ActionKind.UPDATE_DNS)
            assertEquals(ActionOutcome.DONE, updated.getOrThrow())
            val same =
                connector(
                    "OK\n203.0.113.7\n\nNOCHANGE",
                ).perform(DuckDnsConnector.DYNAMIC_DNS, credentials, "myhome", ActionKind.UPDATE_DNS)
            assertEquals(ActionOutcome.NO_CHANGE, same.getOrThrow())
            val url = requests.first().url
            assertEquals("https", url.protocol.name)
            assertEquals("myhome", url.parameters["domains"])
        }

    @Test
    fun koIsAuthError() =
        runTest {
            val result = connector("KO").perform(DuckDnsConnector.DYNAMIC_DNS, credentials, "myhome", ActionKind.UPDATE_DNS)
            assertIs<ConnectorError.AuthExpired>(result.exceptionOrNull())
        }

    @Test
    fun tokenNeverReachesTheLog() =
        runTest {
            connector("OK").perform(DuckDnsConnector.DYNAMIC_DNS, credentials, "myhome", ActionKind.UPDATE_DNS)
            assertEquals(1, logLines.size)
            assertFalse(logLines.single().contains("test-token-0000"))
        }

    @Test
    fun noBackgroundOrTestCallsChangeTheRecord() =
        runTest {
            val c = connector("OK")
            assertTrue(c.fetchUsage(DuckDnsConnector.DYNAMIC_DNS, credentials, Instant.EPOCH).getOrThrow().isEmpty())
            assertIs<ConnectorError.NotAvailable>(c.validate(DuckDnsConnector.DYNAMIC_DNS, credentials).exceptionOrNull())
            assertTrue(requests.isEmpty())
        }
}

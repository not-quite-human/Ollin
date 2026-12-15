package dev.ollin.connector.duckdns

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ActionOutcome
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.MetricReading
import dev.ollin.core.network.ServiceResource
import dev.ollin.core.network.connectorCall
import dev.ollin.core.network.required
import dev.ollin.core.security.Credentials
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import java.time.Instant
import javax.inject.Inject

/**
 * Dynamic DNS. The only API call changes the record, so there is no read-only "Test": the
 * update runs only as a confirmed action. The token travels in the query string (the service's
 * only form); the request logger drops every query string, and HTTPS is enforced.
 */
class DuckDnsConnector
    @Inject
    constructor(
        private val client: HttpClient,
    ) : Connector {
        override val ids: Set<ConnectorId> = setOf(DYNAMIC_DNS)

        override suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
            Result.failure(ConnectorError.NotAvailable())

        override suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>> =
            Result.success(emptyList())

        override suspend fun resources(id: ConnectorId, credentials: Credentials): Result<List<ServiceResource>> =
            connectorCall {
                val domain = credentials.required(DOMAIN)
                listOf(ServiceResource(domain, domain, listOf(ActionKind.UPDATE_DNS)))
            }

        /** Points the subdomain at this device's public IP (the service detects it). */
        override suspend fun perform(
            id: ConnectorId,
            credentials: Credentials,
            resourceId: String,
            action: ActionKind,
        ): Result<ActionOutcome> {
            if (id != DYNAMIC_DNS || action != ActionKind.UPDATE_DNS) return Result.failure(ConnectorError.NotAvailable())
            return connectorCall {
                val text =
                    client
                        .get(UPDATE_URL) {
                            parameter("domains", credentials.required(DOMAIN))
                            parameter("token", credentials.required(TOKEN))
                            parameter("verbose", "true")
                        }.bodyAsText()
                val lines = text.lines().map { it.trim() }
                when (lines.firstOrNull()) {
                    "OK" -> if (lines.any { it == "NOCHANGE" }) ActionOutcome.NO_CHANGE else ActionOutcome.DONE

                    // The service answers KO for a wrong token or a domain the account doesn't own.
                    "KO" -> throw ConnectorError.AuthExpired()

                    else -> throw ConnectorError.Unexpected("response-shape")
                }
            }
        }

        companion object {
            val DYNAMIC_DNS = ConnectorId("dynamic-dns.duckdns")
            const val DOMAIN = "domain"
            const val TOKEN = "token"
            internal const val UPDATE_URL = "https://www.duckdns.org/update"
        }
    }

package dev.ollin.connector.gemini

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.MetricReading
import dev.ollin.core.network.connectorCall
import dev.ollin.core.network.required
import dev.ollin.core.security.Credentials
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import java.time.Instant
import javax.inject.Inject

/**
 * Credential check only: `models.list`, never a prompt. There is no remaining-quota API, so the
 * dashboard shows the limit and the Pacific-midnight countdown. The key goes in the
 * `x-goog-api-key` header, never in the URL (PLAN Q9).
 */
class GeminiConnector
    @Inject
    constructor(
        private val client: HttpClient,
    ) : Connector {
        override val ids: Set<ConnectorId> = setOf(AI_API)

        override suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> {
            if (id != AI_API) return Result.failure(ConnectorError.NotAvailable())
            return connectorCall {
                client.get("$BASE/v1beta/models") {
                    header(KEY_HEADER, credentials.required(API_KEY))
                    parameter("pageSize", 1)
                }
                AccountInfo(label = null)
            }
        }

        override suspend fun fetchUsage(id: ConnectorId, credentials: Credentials, now: Instant): Result<List<MetricReading>> =
            Result.success(emptyList())

        companion object {
            val AI_API = ConnectorId("ai-api.gemini")
            const val API_KEY = "apiKey"
            internal const val BASE = "https://generativelanguage.googleapis.com"
            internal const val KEY_HEADER = "x-goog-api-key"
        }
    }

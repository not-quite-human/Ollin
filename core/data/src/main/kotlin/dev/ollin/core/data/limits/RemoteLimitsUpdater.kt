package dev.ollin.core.data.limits

import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.connectorCall
import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Qualifier

/** The published limits URL from the build (`ollin.limitsUrl`). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultLimitsUrl

/** Conditional GET of the published limits file; the user's override URL wins when set. */
class RemoteLimitsUpdater
    @Inject
    constructor(
        private val client: HttpClient,
        private val repository: LimitsStore,
        private val settings: SettingsRepository,
        @DefaultLimitsUrl private val defaultUrl: String,
    ) {
        /** Success(true) when a newer file was taken, Success(false) when nothing changed. */
        suspend fun update(): Result<Boolean> =
            connectorCall {
                val url =
                    settings.settings
                        .first()
                        .limitsUrl
                        ?.takeIf { it.isNotBlank() } ?: defaultUrl
                val etag = repository.etag()
                val response =
                    client.get(url) {
                        expectSuccess = false
                        etag?.let { header(HttpHeaders.IfNoneMatch, it) }
                    }
                when {
                    response.status == HttpStatusCode.NotModified -> false
                    !response.status.isSuccess() -> throw ConnectorError.ServiceDown(response.status.value)
                    else -> repository.accept(response.bodyAsText(), response.headers[HttpHeaders.ETag])
                }
            }
    }

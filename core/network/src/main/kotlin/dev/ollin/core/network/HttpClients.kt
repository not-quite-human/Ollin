package dev.ollin.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Lenient on purpose: services add fields; a missing optional field must not break a refresh. */
val OllinJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

/**
 * Removes everything that can carry a secret: user info, query string and fragment. Headers are
 * never logged at all, so `Authorization` and API key headers cannot leak through this path.
 */
fun redact(url: Url): String = "${url.protocol.name}://${url.host}${url.encodedPath}" + if (url.encodedQuery.isNotEmpty()) "?…" else ""

/** Refuses any request that is not HTTPS, before it leaves the device. */
internal val HttpsOnly =
    createClientPlugin("HttpsOnly") {
        onRequest { request, _ ->
            if (request.url.protocol != URLProtocol.HTTPS) throw InsecureRequestException()
        }
    }

class InsecureRequestException : IllegalStateException("Only HTTPS requests are allowed")

/** Logs method, redacted URL and status only. Never headers or bodies, in any build type. */
internal fun requestLogger(log: (String) -> Unit) =
    createClientPlugin("OllinLogger") {
        onResponse { response ->
            log("${response.call.request.method.value} ${redact(response.call.request.url)} -> ${response.status.value}")
        }
    }

object HttpClients {
    const val CONNECT_TIMEOUT_MS = 10_000L
    const val REQUEST_TIMEOUT_MS = 30_000L

    /** [log] is null in release builds: nothing about requests is logged there. */
    fun create(engine: HttpClientEngine, log: ((String) -> Unit)? = null): HttpClient =
        HttpClient(engine) {
            expectSuccess = true
            install(HttpsOnly)
            install(HttpTimeout) {
                connectTimeoutMillis = CONNECT_TIMEOUT_MS
                requestTimeoutMillis = REQUEST_TIMEOUT_MS
            }
            install(ContentNegotiation) { json(OllinJson) }
            if (log != null) install(requestLogger(log))
        }
}

package dev.ollin.core.network

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import java.io.IOException

/** Runs one connector call and maps every failure to a typed [ConnectorError]. */
suspend fun <T> connectorCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ConnectorError) {
        Result.failure(e)
    } catch (e: InsecureRequestException) {
        Result.failure(ConnectorError.Unexpected("insecure-url"))
    } catch (e: ResponseException) {
        Result.failure(e.toConnectorError())
    } catch (e: HttpRequestTimeoutException) {
        Result.failure(ConnectorError.Network(e))
    } catch (e: ConnectTimeoutException) {
        Result.failure(ConnectorError.Network(e))
    } catch (e: IOException) {
        Result.failure(ConnectorError.Network(e))
    } catch (e: SerializationException) {
        Result.failure(ConnectorError.Unexpected("response-shape"))
    } catch (e: IllegalArgumentException) {
        Result.failure(ConnectorError.Unexpected("response-shape"))
    }

internal fun ResponseException.toConnectorError(): ConnectorError {
    val status = response.status
    return when {
        status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden -> {
            ConnectorError.AuthExpired()
        }

        status == HttpStatusCode.NotFound -> {
            ConnectorError.NotFound()
        }

        status == HttpStatusCode.TooManyRequests -> {
            ConnectorError.RateLimited(response.headers[HttpHeaders.RetryAfter]?.toLongOrNull())
        }

        status.value >= 500 -> {
            ConnectorError.ServiceDown(status.value)
        }

        else -> {
            ConnectorError.Unexpected("http-${status.value}")
        }
    }
}

/** Short, stable code stored with a connection; the UI maps it to a localized message. */
val ConnectorError.code: String get() = message ?: "unexpected"

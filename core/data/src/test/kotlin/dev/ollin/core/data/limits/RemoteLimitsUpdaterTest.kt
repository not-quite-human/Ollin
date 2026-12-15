package dev.ollin.core.data.limits

import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.model.Contrast
import dev.ollin.core.model.UserSettings
import dev.ollin.core.network.HttpClients
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RemoteLimitsUpdaterTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val store = FakeStore()
    private val settings = FakeSettings()

    private fun updater(status: HttpStatusCode, body: String = "{}") =
        RemoteLimitsUpdater(
            HttpClients.create(
                MockEngine { request ->
                    requests += request
                    respond(body, status, headersOf(HttpHeaders.ETag, "\"v2\""))
                },
            ),
            store,
            settings,
            "https://limits.example.org/limits.json",
        )

    @Test
    fun sendsStoredEtagAndTreatsNotModifiedAsNoChange() =
        runTest {
            store.etag = "\"v1\""
            assertEquals(false, updater(HttpStatusCode.NotModified).update().getOrThrow())
            assertEquals("\"v1\"", requests.single().headers[HttpHeaders.IfNoneMatch])
            assertTrue(store.accepted.isEmpty())
        }

    @Test
    fun hands200BodyAndEtagToTheStore() =
        runTest {
            assertTrue(updater(HttpStatusCode.OK, "{\"version\":2}").update().getOrThrow())
            assertEquals<List<Pair<String, String?>>>(listOf("{\"version\":2}" to "\"v2\""), store.accepted)
        }

    @Test
    fun userOverrideUrlWins() =
        runTest {
            settings.state.value = UserSettings(limitsUrl = "https://mirror.example.org/l.json")
            updater(HttpStatusCode.NotModified).update()
            assertEquals("mirror.example.org", requests.single().url.host)
        }

    @Test
    fun serverErrorKeepsCurrentFile() =
        runTest {
            assertTrue(updater(HttpStatusCode.InternalServerError).update().isFailure)
            assertFalse(store.accepted.isNotEmpty())
        }
}

private class FakeStore : LimitsStore {
    var etag: String? = null
    val accepted = mutableListOf<Pair<String, String?>>()

    override suspend fun etag() = etag

    override suspend fun accept(text: String, etag: String?): Boolean {
        accepted += text to etag
        return true
    }
}

private class FakeSettings : SettingsRepository {
    val state = MutableStateFlow(UserSettings())
    override val settings = state

    override suspend fun setZone(zone: ZoneId) = Unit

    override suspend fun setRefreshHours(hours: Int) = Unit

    override suspend fun setDynamicColor(enabled: Boolean) = Unit

    override suspend fun setContrast(contrast: Contrast) = Unit

    override suspend fun setBiometricLock(enabled: Boolean) = Unit

    override suspend fun setAlerts(enabled: Boolean) = Unit

    override suspend fun setLimitsUrl(url: String?) = Unit

    override suspend fun clear() = Unit
}

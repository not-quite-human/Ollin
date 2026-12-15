package dev.ollin.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.ollin.core.data.settings.DataStoreSettingsRepository
import dev.ollin.core.model.Contrast
import dev.ollin.core.model.UserSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SettingsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun TestScope.repo(): DataStoreSettingsRepository {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "s.preferences_pb") }
        return DataStoreSettingsRepository(store)
    }

    @Test fun `defaults are istanbul, six hours, no dynamic color`() =
        runTest(UnconfinedTestDispatcher()) {
            assertEquals(UserSettings(), repo().settings.first())
            assertEquals(ZoneId.of("Europe/Istanbul"), UserSettings().zone)
        }

    @Test fun `values round trip`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = repo()
            repo.setZone(ZoneId.of("America/Los_Angeles"))
            repo.setRefreshHours(12)
            repo.setDynamicColor(true)
            repo.setContrast(Contrast.HIGH)
            repo.setLimitsUrl(" https://example.com/limits.json ")
            val s = repo.settings.first()
            assertEquals(ZoneId.of("America/Los_Angeles"), s.zone)
            assertEquals(12, s.refreshHours)
            assertEquals(true, s.dynamicColor)
            assertEquals(Contrast.HIGH, s.contrast)
            assertEquals("https://example.com/limits.json", s.limitsUrl)
            repo.clear()
            assertEquals(UserSettings(), repo.settings.first())
        }

    @Test fun `rejects http limits url and odd intervals`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = repo()
            assertFailsWith<IllegalArgumentException> { repo.setLimitsUrl("http://example.com") }
            assertFailsWith<IllegalArgumentException> { repo.setRefreshHours(5) }
        }
}

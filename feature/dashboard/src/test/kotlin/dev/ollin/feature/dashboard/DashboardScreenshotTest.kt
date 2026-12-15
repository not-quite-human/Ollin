package dev.ollin.feature.dashboard

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.ollin.core.data.usage.MetricValue
import dev.ollin.core.data.usage.buildUsageItems
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34], qualifiers = "w400dp-h1100dp-xxhdpi")
class DashboardScreenshotTest {
    private val config = LimitsParser.parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText()).getOrThrow()
    private val now = Instant.parse("2026-12-15T05:00:00Z")
    private val created = Instant.parse("2026-12-01T09:00:00Z")
    private val refreshed = Instant.parse("2026-12-15T04:10:00Z")
    private val content =
        DashboardUiState.Content(
            buildUsageItems(
                listOf(
                    Connection(1, ConnectorId("serverless.cf-workers"), "API'm", created, lastRefreshAt = refreshed),
                    Connection(2, ConnectorId("static-hosting.cf-pages"), "Portfolyo sitem", created, refreshed, lastError = "auth"),
                    Connection(3, ConnectorId("postgres.render"), "Deneme DB", created, lastRefreshAt = refreshed),
                ),
                config,
                now,
                mapOf(
                    (1L to "requests") to MetricValue(83_500.0, MetricSource.API),
                    (2L to "builds") to MetricValue(320.0, MetricSource.LOCAL_ESTIMATE),
                    (3L to "expiry") to
                        MetricValue(
                            14.0,
                            MetricSource.API,
                            createdAt = created,
                            expiresAt = Instant.parse("2026-12-31T09:00:00Z"),
                            resourceLabel = "notes-db",
                        ),
                ),
            ),
            ZoneId.of("Europe/Istanbul"),
            now,
            lastRefresh = refreshed,
        )

    private fun shot(name: String, dark: Boolean, state: DashboardUiState) =
        captureRoboImage("src/test/snapshots/$name.png") {
            OllinTheme(darkTheme = dark) { DashboardScreen(state, onAdd = {}, onDelete = {}) }
        }

    @Config(qualifiers = "+tr")
    @Test
    fun dashboardTr() {
        shot("dashboard_light_tr", false, content)
        shot("dashboard_dark_tr", true, content)
    }

    @Config(qualifiers = "+en")
    @Test
    fun dashboardEn() = shot("dashboard_light_en", false, content)

    @Config(qualifiers = "+tr")
    @Test
    fun emptyTr() = shot("dashboard_empty_tr", false, DashboardUiState.Empty)
}

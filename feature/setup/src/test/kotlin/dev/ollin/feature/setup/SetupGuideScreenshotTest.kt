package dev.ollin.feature.setup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.model.ConnectorId
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34], qualifiers = "w400dp-h1400dp-xxhdpi")
class SetupGuideScreenshotTest {
    private val config = LimitsParser.parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText()).getOrThrow()
    private val connector = config.connector(ConnectorId("serverless.cf-workers"))!!

    private fun shot(name: String, dark: Boolean) =
        captureRoboImage("src/test/snapshots/$name.png") {
            OllinTheme(darkTheme = dark) {
                SetupGuideScreen(connector, mapOf("sign-up" to true), onBack = {}, onStepDone = {
                    _,
                    _,
                    ->
                }, onAdd = {}, today = LocalDate.of(2026, 12, 15))
            }
        }

    @Config(qualifiers = "+tr")
    @Test
    fun guideTr() = shot("setup_guide_light_tr", false)

    @Config(qualifiers = "+en")
    @Test
    fun guideEn() = shot("setup_guide_dark_en", true)

    @Config(qualifiers = "+tr")
    @Test
    fun addConnectionTr() =
        captureRoboImage("src/test/snapshots/add_connection_tr.png") {
            OllinTheme(darkTheme = false) { AddConnectionScreen(config.connectors.groupBy { it.category }, onOpenGuide = {}) }
        }
}

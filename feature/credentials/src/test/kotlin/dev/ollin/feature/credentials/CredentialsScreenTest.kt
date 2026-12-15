package dev.ollin.feature.credentials

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34], qualifiers = "w400dp-h900dp-xxhdpi")
class CredentialsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val token = "test-token-0000"
    private val config = LimitsParser.parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText()).getOrThrow()
    private val state =
        CredentialsUiState(
            connection = Connection(1, ConnectorId("serverless.cf-workers"), "API'm", Instant.EPOCH),
            connector = config.connector(ConnectorId("serverless.cf-workers")),
            values = mapOf("accountId" to "acc-123", "apiToken" to token),
            hasSaved = true,
        )

    private var revealRequests = 0

    /** What is drawn on screen (EditableText), not the field's raw input. */
    private fun showsText(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private fun show() =
        compose.setContent {
            OllinTheme(darkTheme = false) {
                CredentialsScreen(state, {}, { _, _ -> }, {}, {}, {}, onRequestReveal = { reveal ->
                    revealRequests++
                    reveal()
                })
            }
        }

    @Config(qualifiers = "+en")
    @Test
    fun `token is masked by default and reveal goes through the gate`() {
        show()
        compose.onAllNodes(showsText(token)).assertCountEquals(0)
        compose.onNodeWithContentDescription("Show API token").performClick()
        assertEquals(1, revealRequests)
        compose.onAllNodes(showsText(token)).assertCountEquals(1)
    }

    @Config(qualifiers = "+tr")
    @Test
    fun maskedScreenshot() {
        show()
        compose.onRoot().captureRoboImage("src/test/snapshots/credentials_masked_tr.png")
    }
}

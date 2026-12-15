package dev.ollin.feature.actions

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ServiceResource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34], qualifiers = "w400dp-h900dp-xxhdpi")
class ActionsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val api = ServiceResource("srv-1", "api", listOf(ActionKind.REDEPLOY, ActionKind.SUSPEND))
    private val state =
        ActionsUiState(
            connection = Connection(1, ConnectorId("web-service.render"), "Web servisim", Instant.EPOCH),
            resources =
                ResourcesState.Loaded(
                    listOf(api, ServiceResource("srv-2", "old-api", listOf(ActionKind.RESUME))),
                ),
        )

    @Config(qualifiers = "+tr")
    @Test
    fun pickingAnActionOnlyAsksForConfirmation() {
        var requested: Pair<ServiceResource, ActionKind>? = null
        var confirmed = false
        compose.setContent {
            OllinTheme {
                ActionsScreen(
                    state = state,
                    onBack = {},
                    onRequest = { r, a -> requested = r to a },
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Askıya al").performClick()
        assertEquals(api to ActionKind.SUSPEND, requested)
        assertEquals(false, confirmed)
        compose.onRoot().captureRoboImage("src/test/snapshots/actions_list_tr.png")
    }

    @Config(qualifiers = "+tr")
    @Test
    fun confirmationDialogStatesTheEffect() {
        compose.setContent {
            OllinTheme {
                ActionsScreen(
                    state = state.copy(pending = PendingAction(api, ActionKind.REDEPLOY)),
                    onBack = {},
                    onRequest = { _, _ -> },
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("\"api\" yeniden derlenip dağıtılır. Derleme, hizmetin derleme hakkından düşer.").assertIsDisplayed()
        compose.onNodeWithText("Vazgeç").assertIsDisplayed()
        assertNull(state.result)
    }
}

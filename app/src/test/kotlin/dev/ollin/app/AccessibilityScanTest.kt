package dev.ollin.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.ollin.core.data.usage.MetricValue
import dev.ollin.core.data.usage.buildUsageItems
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.model.Connection
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import dev.ollin.core.model.UserSettings
import dev.ollin.feature.actions.ActionsScreen
import dev.ollin.feature.actions.ActionsUiState
import dev.ollin.feature.actions.ResourcesState
import dev.ollin.feature.credentials.CredentialsScreen
import dev.ollin.feature.credentials.CredentialsUiState
import dev.ollin.feature.dashboard.DashboardScreen
import dev.ollin.feature.dashboard.DashboardUiState
import dev.ollin.feature.settings.AboutScreen
import dev.ollin.feature.settings.LicensesScreen
import dev.ollin.feature.settings.SettingsScreen
import dev.ollin.feature.settings.ZonePickerScreen
import dev.ollin.feature.setup.AddConnectionScreen
import dev.ollin.feature.setup.SetupGuideScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Accessibility pass over every user-facing screen: labelled controls, 48 dp targets, headings,
 * merged usage-card semantics, progress info, toggle roles and no live regions.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34], qualifiers = "w400dp-h1200dp-xxhdpi")
class AccessibilityScanTest {
    @get:Rule val compose = createComposeRule()

    private val config = LimitsParser.parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText()).getOrThrow()
    private val connectorId = ConnectorId("serverless.cf-workers")
    private val connector = config.connector(connectorId)!!
    private val now = Instant.parse("2026-12-15T05:00:00Z")
    private val connection = Connection(1, connectorId, "My API", Instant.parse("2026-12-01T09:00:00Z"), now)
    private val dashboard =
        DashboardUiState.Content(
            items =
                buildUsageItems(
                    listOf(connection),
                    config,
                    now,
                    mapOf((1L to "requests") to MetricValue(83_500.0, MetricSource.API)),
                ),
            zone = ZoneId.of("Europe/Istanbul"),
            now = now,
            lastRefresh = now,
        )

    private fun render(content: @Composable () -> Unit) {
        compose.setContent { OllinTheme(darkTheme = false) { content() } }
        compose.waitForIdle()
        scan()
    }

    private fun SemanticsNode.selfAndDescendants(): Sequence<SemanticsNode> =
        sequence {
            yield(this@selfAndDescendants)
            children.forEach { yieldAll(it.selfAndDescendants()) }
        }

    /** Fails with the concrete node when a control is unlabeled, too small or a live region. */
    private fun scan() {
        val root = compose.onRoot().fetchSemanticsNode()
        val density = root.layoutInfo.density.density
        val minTarget = 48f * density
        val problems = mutableListOf<String>()
        for (node in root.selfAndDescendants()) {
            val clickable = node.config.getOrNull(SemanticsActions.OnClick) != null
            if (clickable) {
                val text =
                    node.config
                        .getOrNull(SemanticsProperties.Text)
                        ?.joinToString(" ") { it.text }
                        .orEmpty()
                val description =
                    node.config
                        .getOrNull(SemanticsProperties.ContentDescription)
                        ?.joinToString(" ")
                        .orEmpty()
                val textInput = node.config.getOrNull(SemanticsActions.SetText) != null
                if (!textInput && text.isBlank() && description.isBlank()) {
                    problems += "Clickable node has no label: ${describe(node)}"
                }
                // Material 3 controls draw at 40 dp but reserve a 48 dp slot on the same layout node
                // (minimumInteractiveComponentSize), and touches anywhere in that slot reach them.
                // Measure the reserved slot, not just the drawn bounds.
                val width = maxOf(node.size.width, node.layoutInfo.width)
                val height = maxOf(node.size.height, node.layoutInfo.height)
                if (width < minTarget || height < minTarget) {
                    problems += "Touch target ${width}x${height}px < 48dp: ${describe(node)}"
                }
            }
            if (node.config.getOrNull(SemanticsProperties.LiveRegion) != null) {
                problems += "Countdown/status uses a live region: ${describe(node)}"
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    private fun describe(node: SemanticsNode): String {
        val text =
            node.config
                .getOrNull(SemanticsProperties.Text)
                ?.joinToString(" ") { it.text }
                .orEmpty()
        val description =
            node.config
                .getOrNull(SemanticsProperties.ContentDescription)
                ?.joinToString(" ")
                .orEmpty()
        val role = node.config.getOrNull(SemanticsProperties.Role)
        return "text=\"$text\" description=\"$description\" role=$role bounds=${node.size}"
    }

    private fun hasHeading(): Boolean =
        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .fetchSemanticsNodes()
            .isNotEmpty()

    private fun cardNode(): SemanticsNode =
        compose
            .onNode(
                SemanticsMatcher("usage card merged spoken summary") { node ->
                    node.config
                        .getOrNull(SemanticsProperties.ContentDescription)
                        .orEmpty()
                        .any { it.startsWith("My API, Serverless functions") }
                },
            ).fetchSemanticsNode()

    @Config(qualifiers = "+en")
    @Test
    fun dashboard() {
        render { DashboardScreen(dashboard, onAdd = {}, onDelete = {}) }
        assertTrue(hasHeading())
        val card = cardNode()
        assertNotNull(card.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo))
        assertEquals("83,500 / 100,000 requests", card.config.getOrNull(SemanticsProperties.StateDescription))
    }

    @Config(qualifiers = "+en")
    @Test
    fun setupGuide() {
        var toggled: Pair<String, Boolean>? = null
        val firstStep = connector.setup.first()
        render {
            SetupGuideScreen(
                connector,
                mapOf(firstStep.id to true),
                onBack = {},
                onStepDone = { id, done -> toggled = id to done },
                onAdd = {},
            )
        }
        assertTrue(hasHeading())
        val expected = "1. ${firstStep.title.en}, done"
        val step =
            compose
                .onNode(
                    SemanticsMatcher("step checkbox") { node ->
                        node.config
                            .getOrNull(SemanticsProperties.ContentDescription)
                            .orEmpty()
                            .any { it == expected }
                    },
                ).fetchSemanticsNode()
        assertEquals(Role.Checkbox, step.config.getOrNull(SemanticsProperties.Role))
        assertEquals(ToggleableState.On, step.config.getOrNull(SemanticsProperties.ToggleableState))
        assertNotNull(step.config.getOrNull(SemanticsActions.OnClick))
        compose.onNodeWithContentDescription(expected).performClick()
        assertEquals(firstStep.id to false, toggled)
    }

    @Config(qualifiers = "+en")
    @Test
    fun addConnection() {
        render { AddConnectionScreen(config.connectors.groupBy { it.category }, onOpenGuide = {}) }
        assertTrue(hasHeading())
    }

    @Config(qualifiers = "+en")
    @Test
    fun credentials() {
        render {
            CredentialsScreen(
                state =
                    CredentialsUiState(
                        connection = connection,
                        connector = connector,
                        values = mapOf("accountId" to "acc-123", "apiToken" to "test-token-0000"),
                        hasSaved = true,
                    ),
                onBack = {},
                onValueChange = { _, _ -> },
                onSave = {},
                onTest = {},
                onDelete = {},
                onRequestReveal = {},
            )
        }
        assertTrue(hasHeading())
    }

    @Config(qualifiers = "+en")
    @Test
    fun actions() {
        render { ActionsScreen(ActionsUiState(connection = connection, resources = ResourcesState.NoCredentials), {}, { _, _ -> }, {}, {}) }
    }

    @Config(qualifiers = "+en")
    @Test
    fun settings() {
        render {
            SettingsScreen(
                settings = UserSettings(zone = ZoneId.of("Europe/Istanbul")),
                onDynamicColor = {},
                onContrast = {},
                onBiometricLock = {},
                onAlerts = {},
                onWipe = {},
                onRefreshHours = {},
                onLimitsUrl = { true },
                onOpenZonePicker = {},
                onOpenAbout = {},
                onOpenLicenses = {},
            )
        }
        assertTrue(hasHeading())
        val switches =
            compose
                .onAllNodes(
                    SemanticsMatcher("switch row") { node ->
                        node.config.getOrNull(SemanticsProperties.Role) == Role.Switch &&
                            node.config.getOrNull(SemanticsProperties.ToggleableState) != null
                    },
                ).fetchSemanticsNodes()
        assertTrue(switches.isNotEmpty())
    }

    @Config(qualifiers = "+en")
    @Test
    fun zonePicker() {
        render { ZonePickerScreen(ZoneId.of("Africa/Abidjan"), onBack = {}, onSelect = {}) }
        val selected = compose.onNodeWithText("Africa/Abidjan").fetchSemanticsNode()
        assertEquals(Role.RadioButton, selected.config.getOrNull(SemanticsProperties.Role))
        assertEquals(true, selected.config.getOrNull(SemanticsProperties.Selected))
    }

    @Config(qualifiers = "+en")
    @Test
    fun aboutAndLicenses() {
        render { AboutScreen(versionName = "1.0.0", onBack = {}) }
        assertTrue(hasHeading())
    }

    @Config(qualifiers = "+en")
    @Test
    fun licenses() {
        render { LicensesScreen(onBack = {}) }
        assertTrue(hasHeading())
    }
}

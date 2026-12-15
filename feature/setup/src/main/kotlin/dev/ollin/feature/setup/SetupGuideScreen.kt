package dev.ollin.feature.setup

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.component.SectionHeader
import dev.ollin.core.designsystem.component.currentLocale
import dev.ollin.core.designsystem.component.localized
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.limits.ConnectorConfig
import dev.ollin.core.limits.SetupStep
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val STALE_DAYS = 90

@Composable
fun SetupGuideRoute(onBack: () -> Unit, onAdded: (Long) -> Unit, viewModel: SetupGuideViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val connector = state.connector ?: return
    SetupGuideScreen(
        connector = connector,
        progress = state.progress,
        onBack = onBack,
        onStepDone = viewModel::setStepDone,
        onAdd = { viewModel.addConnection(it, onAdded) },
    )
}

@Composable
fun SetupGuideScreen(
    connector: ConnectorConfig,
    progress: Map<String, Boolean>,
    onBack: () -> Unit,
    onStepDone: (String, Boolean) -> Unit,
    onAdd: (String) -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    val context = LocalContext.current
    val locale = currentLocale()
    var nickname by rememberSaveable { mutableStateOf("") }
    Scaffold(
        topBar = {
            // Identification layer: the service name appears here as plain text only.
            OllinTopBar(
                stringResource(R.string.setup_connect_title, connector.displayName),
                onBack = onBack,
                backLabel = stringResource(R.string.setup_back),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            // Identification layer: the service name appears here as plain text only.
            Text(
                stringResource(R.string.setup_connect_title, connector.displayName),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            val verified = connector.verifiedOnDate
            val verifiedText = DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(verified)
            val stale = ChronoUnit.DAYS.between(verified, today) > STALE_DAYS
            Text(
                stringResource(if (stale) R.string.setup_verified_old else R.string.setup_verified, verifiedText),
                style = MaterialTheme.typography.bodySmall,
                color = if (stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (connector.requiresCard) {
                Text(stringResource(R.string.setup_card_note), style = MaterialTheme.typography.bodySmall)
            }

            SectionHeader(stringResource(R.string.setup_steps))
            connector.setup.forEachIndexed { index, step ->
                StepCard(index + 1, step, progress[step.id] == true, onStepDone, onOpen = { url -> openUrl(context, url) })
            }

            SectionHeader(stringResource(R.string.setup_scopes))
            val credential = connector.credential
            if (credential == null) {
                Text(stringResource(R.string.setup_no_api), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(stringResource(R.string.setup_scopes_intro), style = MaterialTheme.typography.bodyMedium)
                credential.scopes.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(MAX_NICKNAME) },
                label = { Text(stringResource(R.string.setup_nickname)) },
                supportingText = { Text(stringResource(R.string.setup_nickname_hint)) },
                singleLine = true,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.m),
            )
            Button(
                onClick = { onAdd(nickname) },
                enabled = nickname.isNotBlank(),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = Spacing.xl),
            ) { Text(stringResource(R.string.setup_add_connection)) }
        }
    }
}

private const val MAX_NICKNAME = 40

@Composable
private fun StepCard(number: Int, step: SetupStep, done: Boolean, onStepDone: (String, Boolean) -> Unit, onOpen: (String) -> Unit) {
    val title = localized(step.title)
    val spoken = stringResource(if (done) R.string.setup_step_done else R.string.setup_step_not_done, "$number. $title")
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.m)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(done, role = Role.Checkbox) { onStepDone(step.id, it) }
                        .semantics { contentDescription = spoken },
            ) {
                Checkbox(checked = done, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                Text("$number. $title", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = Spacing.s))
            }
            Text(localized(step.body), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = Spacing.xs))
            step.link?.let { link ->
                TextButton(onClick = { onOpen(link) }) { Text(stringResource(R.string.setup_open_link)) }
            }
        }
    }
}

/** Links open in Custom Tabs: the service's own page, never scraped or embedded. */
private fun openUrl(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    CustomTabsIntent
        .Builder()
        .setShowTitle(true)
        .build()
        .launchUrl(context, Uri.parse(url))
}

package dev.ollin.feature.actions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.component.SectionHeader
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ActionOutcome
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.ServiceResource

@Composable
fun ActionsRoute(onBack: () -> Unit, viewModel: ActionsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ActionsScreen(
        state = state,
        onBack = onBack,
        onRequest = viewModel::request,
        onConfirm = viewModel::confirm,
        onDismiss = viewModel::dismiss,
        onRetry = viewModel::load,
        onResultShown = viewModel::clearResult,
    )
}

@Composable
fun ActionsScreen(
    state: ActionsUiState,
    onBack: () -> Unit,
    onRequest: (ServiceResource, ActionKind) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit = {},
    onResultShown: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val resultText = state.result?.let { resultText(it) }
    LaunchedEffect(resultText) {
        if (resultText != null) {
            snackbar.showSnackbar(resultText)
            onResultShown()
        }
    }
    Scaffold(
        topBar = {
            OllinTopBar(
                title = state.connection?.nickname ?: stringResource(R.string.actions_title),
                onBack = onBack,
                backLabel = stringResource(R.string.actions_back),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.running) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (val resources = state.resources) {
                ResourcesState.Loading -> {
                    Box(Modifier.fillMaxSize())
                }

                ResourcesState.NoCredentials -> {
                    Message(stringResource(R.string.actions_no_credentials))
                }

                is ResourcesState.Failed -> {
                    Message(errorText(resources.error)) {
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.actions_retry)) }
                    }
                }

                is ResourcesState.Loaded -> {
                    if (resources.resources.none { it.actions.isNotEmpty() }) {
                        Message(stringResource(R.string.actions_none))
                    } else {
                        ResourceList(resources, state.running, onRequest)
                    }
                }
            }
        }
    }
    state.pending?.let { pending ->
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.actions_confirm_title, actionLabel(pending.action), pending.resource.label)) },
            text = { Text(confirmBody(pending.action, pending.resource.label)) },
            confirmButton = { TextButton(onClick = onConfirm) { Text(actionLabel(pending.action)) } },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.actions_cancel)) } },
        )
    }
}

@Composable
private fun ResourceList(
    resources: ResourcesState.Loaded,
    running: Boolean,
    onRequest: (ServiceResource, ActionKind) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = Spacing.screenMargin, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
    ) {
        item { SectionHeader(stringResource(R.string.actions_section)) }
        items(resources.resources, key = { it.id }) { resource ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(resource.label, style = MaterialTheme.typography.titleMedium)
                    if (resource.actions.isEmpty()) {
                        Text(
                            stringResource(R.string.actions_nothing_for_resource),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        resource.actions.forEach { action ->
                            OutlinedButton(onClick = { onRequest(resource, action) }, enabled = !running) { Text(actionLabel(action)) }
                        }
                    }
                }
            }
        }
        item {
            Text(
                stringResource(R.string.actions_permission_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.s),
            )
        }
    }
}

@Composable
private fun Message(text: String, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.padding(Spacing.screenMargin), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
        action?.invoke()
    }
}

@Composable
internal fun actionLabel(action: ActionKind): String =
    stringResource(
        when (action) {
            ActionKind.REDEPLOY -> R.string.action_redeploy
            ActionKind.SUSPEND -> R.string.action_suspend
            ActionKind.RESUME -> R.string.action_resume
            ActionKind.RESTORE -> R.string.action_restore
            ActionKind.UPDATE_DNS -> R.string.action_update_dns
        },
    )

@Composable
private fun confirmBody(action: ActionKind, label: String): String =
    stringResource(
        when (action) {
            ActionKind.REDEPLOY -> R.string.action_redeploy_body
            ActionKind.SUSPEND -> R.string.action_suspend_body
            ActionKind.RESUME -> R.string.action_resume_body
            ActionKind.RESTORE -> R.string.action_restore_body
            ActionKind.UPDATE_DNS -> R.string.action_update_dns_body
        },
        label,
    )

@Composable
private fun resultText(result: ActionResult): String =
    when (result) {
        is ActionResult.Success -> {
            if (result.outcome == ActionOutcome.NO_CHANGE) {
                stringResource(R.string.actions_result_no_change, result.resourceLabel)
            } else {
                stringResource(R.string.actions_result_done, actionLabel(result.action), result.resourceLabel)
            }
        }

        is ActionResult.Failure -> {
            errorText(result.error)
        }
    }

@Composable
private fun errorText(error: ConnectorError): String =
    when (error) {
        is ConnectorError.AuthExpired -> {
            stringResource(R.string.actions_error_auth)
        }

        is ConnectorError.RateLimited -> {
            stringResource(R.string.actions_error_rate_limited)
        }

        is ConnectorError.Network -> {
            stringResource(R.string.actions_error_network)
        }

        is ConnectorError.ServiceDown -> {
            stringResource(R.string.actions_error_service_down)
        }

        is ConnectorError.NotFound -> {
            stringResource(R.string.actions_error_not_found)
        }

        is ConnectorError.NotAvailable -> {
            stringResource(R.string.actions_none)
        }

        is ConnectorError.Unexpected -> {
            if (error.message == "http-402") {
                stringResource(R.string.actions_error_payment)
            } else {
                stringResource(R.string.actions_error_other)
            }
        }
    }

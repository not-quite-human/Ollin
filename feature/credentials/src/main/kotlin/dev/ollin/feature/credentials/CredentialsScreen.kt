package dev.ollin.feature.credentials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ollin.core.data.connector.ConnectorError
import dev.ollin.core.designsystem.component.OllinIcons
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.component.localized
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.limits.CredentialField

@Composable
fun CredentialsRoute(onBack: () -> Unit, viewModel: CredentialsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val title = stringResource(R.string.biometric_title)
    val subtitle = stringResource(R.string.biometric_subtitle)
    SecureWindow()
    CredentialsScreen(
        state = state,
        onBack = onBack,
        onValueChange = viewModel::onValueChange,
        onSave = { viewModel.save() },
        onTest = { viewModel.test() },
        onDelete = { viewModel.delete() },
        onRequestReveal = { reveal ->
            if (state.biometricLock && canAuthenticate(context)) authenticate(context, title, subtitle, reveal) else reveal()
        },
    )
}

@Composable
fun CredentialsScreen(
    state: CredentialsUiState,
    onBack: () -> Unit,
    onValueChange: (String, String) -> Unit,
    onSave: () -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
    onRequestReveal: (reveal: () -> Unit) -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            OllinTopBar(stringResource(R.string.credentials_title), onBack = onBack, backLabel = stringResource(R.string.credentials_back))
        },
    ) { padding ->
        val connector = state.connector ?: return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            // Identification layer: service name as plain text only.
            Text(
                stringResource(R.string.credentials_heading, connector.displayName),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            state.connection?.let {
                Text(stringResource(R.string.credentials_for, it.nickname), style = MaterialTheme.typography.bodyMedium)
            }
            val spec = connector.credential
            if (spec == null) {
                Text(stringResource(R.string.credentials_no_api), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            Text(
                stringResource(R.string.credentials_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            spec.fields.forEach { field ->
                CredentialInput(field, state.values[field.key].orEmpty(), { onValueChange(field.key, it) }, onRequestReveal)
            }
            val complete = spec.fields.all { !state.values[it.key].isNullOrBlank() }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Button(onClick = onSave, enabled = complete) { Text(stringResource(R.string.credentials_save)) }
                OutlinedButton(onClick = onTest, enabled = complete && state.test != TestStatus.Running) {
                    Text(stringResource(R.string.credentials_test))
                }
            }
            if (state.justSaved) Text(stringResource(R.string.credentials_saved), style = MaterialTheme.typography.bodyMedium)
            TestResult(state.test)
            if (state.hasSaved) {
                TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.credentials_delete)) }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.credentials_delete_title)) },
            text = { Text(stringResource(R.string.credentials_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.credentials_delete_confirm)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.credentials_cancel)) } },
        )
    }
}

@Composable
private fun CredentialInput(field: CredentialField, value: String, onChange: (String) -> Unit, onRequestReveal: (() -> Unit) -> Unit) {
    var revealed by rememberSaveable(field.key) { mutableStateOf(false) }
    val label = localized(field.label)
    val toggleLabel = stringResource(if (revealed) R.string.credentials_hide else R.string.credentials_show, label)
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        supportingText = field.hint?.let { hint -> { Text(localized(hint)) } },
        singleLine = true,
        visualTransformation = if (field.secret && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions =
            if (field.secret) {
                KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false)
            } else {
                KeyboardOptions(autoCorrectEnabled = false)
            },
        trailingIcon =
            if (field.secret) {
                {
                    IconButton(onClick = { if (revealed) revealed = false else onRequestReveal { revealed = true } }) {
                        Icon(
                            painterResource(if (revealed) OllinIcons.VisibilityOff else OllinIcons.Visibility),
                            contentDescription = toggleLabel,
                        )
                    }
                }
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TestResult(status: TestStatus) {
    val text =
        when (status) {
            TestStatus.Idle -> {
                return
            }

            TestStatus.Running -> {
                stringResource(R.string.credentials_testing)
            }

            is TestStatus.Ok -> {
                status.account?.let { stringResource(R.string.credentials_test_ok_account, it) }
                    ?: stringResource(R.string.credentials_test_ok)
            }

            is TestStatus.Failed -> {
                stringResource(errorMessage(status.error))
            }
        }
    val color = if (status is TestStatus.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

fun errorMessage(error: ConnectorError): Int =
    when (error) {
        is ConnectorError.AuthExpired -> R.string.error_auth
        is ConnectorError.RateLimited -> R.string.error_rate_limited
        is ConnectorError.NotFound -> R.string.error_not_found
        is ConnectorError.ServiceDown -> R.string.error_service_down
        is ConnectorError.Network -> R.string.error_network
        is ConnectorError.NotAvailable -> R.string.error_not_available
        is ConnectorError.Unexpected -> R.string.error_unexpected
    }

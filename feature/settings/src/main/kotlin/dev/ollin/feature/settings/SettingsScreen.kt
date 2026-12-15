package dev.ollin.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ollin.core.designsystem.component.OllinSegmentedChoice
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.component.SectionHeader
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.model.Contrast
import dev.ollin.core.model.UserSettings

private const val LOCK_AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL

@Composable
fun SettingsRoute(
    onOpenZonePicker: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onWiped: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        onDynamicColor = viewModel::setDynamicColor,
        onContrast = viewModel::setContrast,
        onBiometricLock = viewModel::setBiometricLock,
        onAlerts = viewModel::setAlerts,
        onWipe = { viewModel.wipeAll(onWiped) },
        onRefreshHours = viewModel::setRefreshHours,
        onLimitsUrl = viewModel::setLimitsUrl,
        onOpenZonePicker = onOpenZonePicker,
        onOpenAbout = onOpenAbout,
        onOpenLicenses = onOpenLicenses,
    )
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onDynamicColor: (Boolean) -> Unit,
    onContrast: (Contrast) -> Unit,
    onBiometricLock: (Boolean) -> Unit,
    onAlerts: (Boolean) -> Unit,
    onWipe: () -> Unit,
    onRefreshHours: (Int) -> Unit,
    onLimitsUrl: (String) -> Boolean,
    onOpenZonePicker: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val context = LocalContext.current
    var editingUrl by rememberSaveable { mutableStateOf(false) }
    var confirmWipe by rememberSaveable { mutableStateOf(false) }
    val canLock =
        remember {
            runCatching {
                BiometricManager.from(context).canAuthenticate(LOCK_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
            }.getOrDefault(false)
        }
    Scaffold(topBar = { OllinTopBar(stringResource(R.string.settings_title)) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin),
        ) {
            SectionHeader(stringResource(R.string.settings_section_appearance))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_dynamic_color)) },
                    supportingContent = { Text(stringResource(R.string.settings_dynamic_color_summary)) },
                    trailingContent = { Switch(checked = settings.dynamicColor, onCheckedChange = null) },
                    modifier = Modifier.toggleable(settings.dynamicColor, role = Role.Switch, onValueChange = onDynamicColor),
                )
            }
            if (!settings.dynamicColor) {
                Text(stringResource(R.string.settings_contrast), style = MaterialTheme.typography.bodyMedium)
                OllinSegmentedChoice(
                    options = Contrast.entries,
                    selected = settings.contrast,
                    label = { contrastLabel(it) },
                    onSelect = onContrast,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.s),
                )
            }

            SectionHeader(stringResource(R.string.settings_section_time))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_zone)) },
                supportingContent = { Text(settings.zone.id) },
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenZonePicker),
            )
            Text(stringResource(R.string.settings_refresh), style = MaterialTheme.typography.bodyMedium)
            OllinSegmentedChoice(
                options = UserSettings.REFRESH_CHOICES,
                selected = settings.refreshHours,
                label = { stringResource(R.string.settings_refresh_hours, it) },
                onSelect = onRefreshHours,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.s),
            )

            SectionHeader(stringResource(R.string.settings_section_alerts))
            AlertsToggle(settings.alerts, onAlerts)

            SectionHeader(stringResource(R.string.settings_section_language))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_language)) },
                    supportingContent = { Text(stringResource(R.string.settings_language_summary)) },
                    modifier =
                        Modifier.clickable(role = Role.Button) {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                            )
                        },
                )
            } else {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_language)) },
                    supportingContent = { Text(stringResource(R.string.settings_language_follow_device)) },
                )
            }

            SectionHeader(stringResource(R.string.settings_section_data))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_limits_url)) },
                supportingContent = { Text(settings.limitsUrl ?: stringResource(R.string.settings_limits_url_default)) },
                modifier = Modifier.clickable(role = Role.Button) { editingUrl = true },
            )

            SectionHeader(stringResource(R.string.settings_section_security))
            if (canLock) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_biometric)) },
                    supportingContent = { Text(stringResource(R.string.settings_biometric_summary)) },
                    trailingContent = { Switch(checked = settings.biometricLock, onCheckedChange = null) },
                    modifier = Modifier.toggleable(settings.biometricLock, role = Role.Switch, onValueChange = onBiometricLock),
                )
            }
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_wipe), color = MaterialTheme.colorScheme.error) },
                supportingContent = { Text(stringResource(R.string.settings_wipe_summary)) },
                modifier = Modifier.clickable(role = Role.Button) { confirmWipe = true },
            )

            SectionHeader(stringResource(R.string.settings_section_about))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_about)) },
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAbout),
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_licenses)) },
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenLicenses),
            )
        }
    }
    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text(stringResource(R.string.settings_wipe_title)) },
            text = { Text(stringResource(R.string.settings_wipe_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmWipe = false
                    onWipe()
                }) { Text(stringResource(R.string.settings_wipe_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text(stringResource(R.string.settings_cancel)) } },
        )
    }
    if (editingUrl) {
        LimitsUrlDialog(settings.limitsUrl.orEmpty(), onDismiss = { editingUrl = false }, onSave = { url ->
            onLimitsUrl(url).also { ok -> if (ok) editingUrl = false }
        })
    }
}

@Composable
private fun LimitsUrlDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Boolean) {
    var text by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_limits_url)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_limits_url_hint), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        error = false
                    },
                    singleLine = true,
                    isError = error,
                    supportingText =
                        if (error) {
                            { Text(stringResource(R.string.settings_limits_url_error)) }
                        } else {
                            null
                        },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.s),
                )
            }
        },
        confirmButton = { TextButton(onClick = { error = !onSave(text) }) { Text(stringResource(R.string.settings_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
    )
}

@Composable
private fun contrastLabel(contrast: Contrast): String =
    when (contrast) {
        Contrast.STANDARD -> stringResource(R.string.settings_contrast_standard)
        Contrast.MEDIUM -> stringResource(R.string.settings_contrast_medium)
        Contrast.HIGH -> stringResource(R.string.settings_contrast_high)
    }

/** Turning alerts on asks for the notification permission first on Android 13+. */
@Composable
private fun AlertsToggle(enabled: Boolean, onAlerts: (Boolean) -> Unit) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> onAlerts(granted) }
    val toggle: (Boolean) -> Unit = { on ->
        val needsPermission =
            on &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else onAlerts(on)
    }
    ListItem(
        headlineContent = { Text(stringResource(R.string.settings_alerts)) },
        supportingContent = { Text(stringResource(R.string.settings_alerts_summary)) },
        trailingContent = { Switch(checked = enabled, onCheckedChange = null) },
        modifier = Modifier.toggleable(enabled, role = Role.Switch, onValueChange = toggle),
    )
}

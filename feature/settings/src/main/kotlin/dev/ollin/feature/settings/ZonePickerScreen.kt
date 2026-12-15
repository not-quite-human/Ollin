package dev.ollin.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ollin.core.data.settings.availableZones
import dev.ollin.core.designsystem.component.OllinIcons
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.theme.Spacing
import java.time.ZoneId
import java.util.Locale

@Composable
fun ZonePickerRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    ZonePickerScreen(selected = settings.zone, onBack = onBack, onSelect = {
        viewModel.setZone(it)
        onBack()
    })
}

@Composable
fun ZonePickerScreen(selected: ZoneId, onBack: () -> Unit, onSelect: (ZoneId) -> Unit) {
    val zones = remember { availableZones() }
    var query by rememberSaveable { mutableStateOf("") }
    val filtered =
        remember(query) {
            val q = query.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) zones else zones.filter { it.id.lowercase(Locale.ROOT).contains(q) }
        }
    Scaffold(
        topBar = {
            OllinTopBar(stringResource(R.string.settings_zone), onBack = onBack, backLabel = stringResource(R.string.settings_back))
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text(stringResource(R.string.settings_zone_search)) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.screenMargin, vertical = Spacing.s),
            )
            LazyColumn(Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { zone ->
                    ListItem(
                        headlineContent = { Text(zone.id) },
                        trailingContent =
                            if (zone == selected) {
                                { Icon(painterResource(OllinIcons.Check), contentDescription = null) }
                            } else {
                                null
                            },
                        modifier =
                            Modifier.selectable(
                                selected = zone == selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(zone) },
                            ),
                    )
                }
            }
        }
    }
}

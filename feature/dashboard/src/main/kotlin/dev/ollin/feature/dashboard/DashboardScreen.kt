package dev.ollin.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ollin.core.designsystem.component.OllinIcons
import dev.ollin.core.designsystem.component.OllinPullToRefresh
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.component.SectionHeader
import dev.ollin.core.designsystem.component.UsageCard
import dev.ollin.core.designsystem.component.categoryLabel
import dev.ollin.core.designsystem.component.currentLocale
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.model.Connection
import java.time.format.DateTimeFormatter

@Composable
fun DashboardRoute(
    onAdd: () -> Unit,
    onCredentials: (Long) -> Unit,
    onActions: (Long) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DashboardScreen(
        state,
        onAdd = onAdd,
        onDelete = viewModel::delete,
        onCredentials = onCredentials,
        onRefresh = viewModel::refresh,
        onActions = onActions,
    )
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onAdd: () -> Unit,
    onDelete: (Long) -> Unit,
    onCredentials: (Long) -> Unit = {},
    onRefresh: () -> Unit = {},
    onActions: (Long) -> Unit = {},
) {
    var pendingDelete by remember { mutableStateOf<Connection?>(null) }
    Scaffold(topBar = {
        OllinTopBar(stringResource(R.string.dashboard_title), actions = {
            if (state is DashboardUiState.Content) {
                IconButton(onClick = onRefresh, enabled = !state.refreshing) {
                    Icon(painterResource(OllinIcons.Refresh), contentDescription = stringResource(R.string.dashboard_refresh))
                }
            }
        })
    }) { padding ->
        when (state) {
            DashboardUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding))
            }

            DashboardUiState.Empty -> {
                EmptyState(Modifier.padding(padding), onAdd)
            }

            is DashboardUiState.Content -> {
                OllinPullToRefresh(state.refreshing, onRefresh, Modifier.fillMaxSize().padding(padding)) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = Spacing.screenMargin, vertical = Spacing.s),
                        verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
                    ) {
                        item { LastRefresh(state) }
                        item { SectionHeader(stringResource(R.string.dashboard_section_usage)) }
                        // A refresh error belongs to the connection: show it once, on its first card.
                        val firstOfConnection = state.items.distinctBy { it.connection.id }.toSet()
                        items(state.items, key = { "${it.connection.id}/${it.limit.key}" }) { item ->
                            UsageCard(usageCardState(item, state.zone, state.now, showError = item in firstOfConnection), trailing = {
                                CardMenu(
                                    item.connection,
                                    onCredentials = { onCredentials(item.connection.id) },
                                    onActions = { onActions(item.connection.id) },
                                    onRemove = { pendingDelete = item.connection },
                                )
                            })
                        }
                        if (state.otherConnections.isNotEmpty()) {
                            item { SectionHeader(stringResource(R.string.dashboard_section_other)) }
                            items(state.otherConnections, key = { "other/${it.connection.id}" }) { other ->
                                OtherConnectionCard(other) {
                                    CardMenu(
                                        other.connection,
                                        onCredentials = { onCredentials(other.connection.id) },
                                        onActions = { onActions(other.connection.id) },
                                        onRemove = { pendingDelete = other.connection },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    pendingDelete?.let { connection ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.dashboard_delete_title, connection.nickname)) },
            text = { Text(stringResource(R.string.dashboard_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(connection.id)
                    pendingDelete = null
                }) { Text(stringResource(R.string.dashboard_delete_confirm)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.dashboard_cancel)) } },
        )
    }
}

@Composable
private fun CardMenu(connection: Connection, onCredentials: () -> Unit, onActions: () -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(OllinIcons.More), contentDescription = stringResource(R.string.dashboard_more, connection.nickname))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.dashboard_credentials)) },
                leadingIcon = { Icon(painterResource(OllinIcons.Key), contentDescription = null) },
                onClick = {
                    open = false
                    onCredentials()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.dashboard_actions)) },
                leadingIcon = { Icon(painterResource(OllinIcons.Refresh), contentDescription = null) },
                onClick = {
                    open = false
                    onActions()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.dashboard_delete)) },
                leadingIcon = { Icon(painterResource(OllinIcons.Delete), contentDescription = null) },
                onClick = {
                    open = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun OtherConnectionCard(other: OtherConnection, trailing: @Composable () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).padding(Spacing.l),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(OllinIcons.category(other.category)),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column {
                    Text(other.connection.nickname, style = MaterialTheme.typography.titleMedium)
                    Text(
                        categoryLabel(other.category),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailing()
        }
    }
}

@Composable
private fun LastRefresh(state: DashboardUiState.Content) {
    val locale = currentLocale()
    val text =
        state.lastRefresh?.let {
            stringResource(
                R.string.dashboard_last_refresh,
                DateTimeFormatter.ofPattern("d MMM HH:mm", locale).format(it.atZone(state.zone)),
            )
        } ?: stringResource(R.string.dashboard_never_refreshed)
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun EmptyState(modifier: Modifier, onAdd: () -> Unit) {
    Column(
        modifier.fillMaxSize().padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.dashboard_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.dashboard_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAdd) { Text(stringResource(R.string.dashboard_add)) }
    }
}

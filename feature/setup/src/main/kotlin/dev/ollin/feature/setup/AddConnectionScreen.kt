package dev.ollin.feature.setup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ollin.core.designsystem.component.OllinIcons
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.component.SectionHeader
import dev.ollin.core.designsystem.component.categoryLabel
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.limits.ConnectorConfig
import dev.ollin.core.model.Category

@Composable
fun AddConnectionRoute(onOpenGuide: (String) -> Unit, viewModel: AddConnectionViewModel = hiltViewModel()) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    AddConnectionScreen(groups, onOpenGuide)
}

/** Category first, then the service as plain text (identification layer, brand rules). */
@Composable
fun AddConnectionScreen(groups: Map<Category, List<ConnectorConfig>>, onOpenGuide: (String) -> Unit) {
    Scaffold(topBar = { OllinTopBar(stringResource(R.string.setup_add_title)) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                Text(
                    stringResource(R.string.setup_add_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.s),
                )
            }
            groups.forEach { (category, connectors) ->
                item(key = category.name) {
                    SectionHeader(categoryLabel(category), Modifier.padding(horizontal = Spacing.screenMargin))
                }
                items(connectors, key = { it.id }) { connector ->
                    ListItem(
                        leadingContent = { Icon(painterResource(OllinIcons.category(category)), contentDescription = null) },
                        headlineContent = { Text(connector.displayName) },
                        modifier = Modifier.clickable(role = Role.Button) { onOpenGuide(connector.id) },
                    )
                }
            }
        }
    }
}

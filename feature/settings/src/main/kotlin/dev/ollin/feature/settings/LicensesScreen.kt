package dev.ollin.feature.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.ollin.core.designsystem.component.OllinTopBar
import dev.ollin.core.designsystem.component.SectionHeader
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.designsystem.R as DesignR

private const val APACHE_2 = "Apache License 2.0"

/** Open-source components shipped in the app. Keep in sync with gradle/libs.versions.toml. */
private val libraries =
    listOf(
        "AndroidX (Activity, Compose, Lifecycle, Navigation, Hilt, Room, DataStore, WorkManager, Glance, Biometric, Browser)" to APACHE_2,
        "Material Components for Compose" to APACHE_2,
        "Dagger Hilt" to APACHE_2,
        "Kotlin, kotlinx.coroutines, kotlinx.serialization" to APACHE_2,
        "Ktor" to APACHE_2,
        "OkHttp" to APACHE_2,
        "Tink" to APACHE_2,
    )

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val ofl =
        remember {
            context.resources
                .openRawResource(DesignR.raw.license_inter_ofl)
                .bufferedReader()
                .use { it.readText() }
        }
    val apache =
        remember {
            context.resources
                .openRawResource(DesignR.raw.license_material_symbols_apache)
                .bufferedReader()
                .use { it.readText() }
        }
    Scaffold(
        topBar = {
            OllinTopBar(
                stringResource(R.string.licenses_title),
                onBack = onBack,
                backLabel = stringResource(R.string.settings_back),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item { SectionHeader(stringResource(R.string.licenses_libraries), Modifier.padding(horizontal = Spacing.screenMargin)) }
            items(libraries) { (name, license) ->
                ListItem(headlineContent = { Text(name) }, supportingContent = { Text(license) })
            }
            item { SectionHeader(stringResource(R.string.licenses_font), Modifier.padding(horizontal = Spacing.screenMargin)) }
            item { LicenseText(ofl) }
            item { SectionHeader(stringResource(R.string.licenses_icons), Modifier.padding(horizontal = Spacing.screenMargin)) }
            item { LicenseText(apache) }
        }
    }
}

@Composable
private fun LicenseText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.s),
    )
}

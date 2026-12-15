package dev.ollin.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.ollin.app.R
import dev.ollin.core.designsystem.component.OllinIcons
import dev.ollin.feature.actions.ActionsDestination
import dev.ollin.feature.actions.actionsGraph
import dev.ollin.feature.credentials.CredentialsDestination
import dev.ollin.feature.credentials.credentialsGraph
import dev.ollin.feature.dashboard.DashboardDestination
import dev.ollin.feature.dashboard.dashboardGraph
import dev.ollin.feature.settings.SettingsDestination
import dev.ollin.feature.settings.settingsGraph
import dev.ollin.feature.setup.AddConnectionDestination
import dev.ollin.feature.setup.setupGraph
import kotlin.reflect.KClass

private enum class TopLevel(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    DASHBOARD(DashboardDestination, DashboardDestination::class, R.string.nav_dashboard, OllinIcons.Dashboard),
    ADD(AddConnectionDestination, AddConnectionDestination::class, R.string.nav_add, OllinIcons.Add),
    SETTINGS(SettingsDestination, SettingsDestination::class, R.string.nav_settings, OllinIcons.Settings),
}

/** Single-activity shell: adaptive navigation (bar, rail or drawer by window size) around one NavHost. */
@Composable
fun OllinApp(versionName: String) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevel.entries.forEach { item ->
                val selected = current?.hierarchy?.any { it.hasRoute(item.routeClass) } == true
                item(
                    selected = selected,
                    onClick = { navController.navigateTopLevel(item.route) },
                    icon = { Icon(painterResource(item.icon), contentDescription = null) },
                    label = { Text(stringResource(item.label)) },
                )
            }
        },
    ) {
        NavHost(navController, startDestination = DashboardDestination) {
            dashboardGraph(
                onAdd = { navController.navigateTopLevel(AddConnectionDestination) },
                onCredentials = { navController.navigate(CredentialsDestination(it)) },
                onActions = { navController.navigate(ActionsDestination(it)) },
            )
            setupGraph(navController, onConnectionAdded = { id ->
                navController.navigateTopLevel(DashboardDestination)
                navController.navigate(CredentialsDestination(id))
            })
            credentialsGraph(navController)
            actionsGraph(navController)
            settingsGraph(navController, versionName, onWiped = { navController.navigateTopLevel(DashboardDestination) })
        }
    }
}

private fun NavController.navigateTopLevel(route: Any) =
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

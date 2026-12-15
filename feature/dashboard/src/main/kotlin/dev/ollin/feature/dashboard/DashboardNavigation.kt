package dev.ollin.feature.dashboard

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data object DashboardDestination

fun NavGraphBuilder.dashboardGraph(onAdd: () -> Unit, onCredentials: (Long) -> Unit, onActions: (Long) -> Unit) {
    composable<DashboardDestination> { DashboardRoute(onAdd = onAdd, onCredentials = onCredentials, onActions = onActions) }
}

package dev.ollin.feature.dashboard

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data object DashboardDestination

fun NavGraphBuilder.dashboardGraph() {
    composable<DashboardDestination> { DashboardScreen() }
}

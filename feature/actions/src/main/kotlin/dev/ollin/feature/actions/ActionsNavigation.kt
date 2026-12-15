package dev.ollin.feature.actions

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data class ActionsDestination(val connectionId: Long)

fun NavGraphBuilder.actionsGraph(navController: NavController) {
    composable<ActionsDestination> { ActionsRoute(onBack = navController::popBackStack) }
}

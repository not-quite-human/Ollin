package dev.ollin.feature.setup

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data object AddConnectionDestination

@Serializable data class SetupGuideDestination(val connectorId: String)

fun NavGraphBuilder.setupGraph(navController: NavController, onConnectionAdded: (Long) -> Unit) {
    composable<AddConnectionDestination> {
        AddConnectionRoute(onOpenGuide = { navController.navigate(SetupGuideDestination(it)) })
    }
    composable<SetupGuideDestination> {
        SetupGuideRoute(onBack = navController::popBackStack, onAdded = onConnectionAdded)
    }
}

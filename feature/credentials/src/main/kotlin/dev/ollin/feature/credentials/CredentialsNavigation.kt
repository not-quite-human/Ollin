package dev.ollin.feature.credentials

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data class CredentialsDestination(val connectionId: Long)

fun NavGraphBuilder.credentialsGraph(navController: NavController) {
    composable<CredentialsDestination> { CredentialsRoute(onBack = navController::popBackStack) }
}

package dev.ollin.feature.settings

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data object SettingsDestination

@Serializable data object ZonePickerDestination

@Serializable data object AboutDestination

@Serializable data object LicensesDestination

fun NavGraphBuilder.settingsGraph(navController: NavController, versionName: String, onWiped: () -> Unit) {
    composable<SettingsDestination> {
        SettingsRoute(
            onOpenZonePicker = { navController.navigate(ZonePickerDestination) },
            onOpenAbout = { navController.navigate(AboutDestination) },
            onOpenLicenses = { navController.navigate(LicensesDestination) },
            onWiped = onWiped,
        )
    }
    composable<ZonePickerDestination> { ZonePickerRoute(onBack = navController::popBackStack) }
    composable<AboutDestination> { AboutScreen(versionName, onBack = navController::popBackStack) }
    composable<LicensesDestination> { LicensesScreen(onBack = navController::popBackStack) }
}

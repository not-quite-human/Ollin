package dev.ollin.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Saturated color is reserved for meaning: warning (>= 80 %) and critical (>= 95 %, expired,
 * failed). Always shown together with an icon and text.
 */
@Immutable
data class StatusColors(
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

// Amber tones (HCT hue ~75) at the same tone steps Material uses for error.
internal val LightStatusColors =
    StatusColors(
        warning = Color(0xFF7A5900),
        onWarning = Color(0xFFFFFFFF),
        warningContainer = Color(0xFFFFDEA6),
        onWarningContainer = Color(0xFF5C4200),
    )

internal val DarkStatusColors =
    StatusColors(
        warning = Color(0xFFF5BE48),
        onWarning = Color(0xFF402D00),
        warningContainer = Color(0xFF5C4200),
        onWarningContainer = Color(0xFFFFDEA6),
    )

internal val LightHighContrastStatusColors = LightStatusColors.copy(warning = Color(0xFF4A3500), onWarningContainer = Color(0xFF2A1D00))
internal val DarkHighContrastStatusColors = DarkStatusColors.copy(warning = Color(0xFFFFD58A), onWarningContainer = Color(0xFFFFF0DA))

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

package dev.ollin.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Neutral graphite placeholder; replaced by the full Material Theme Builder export in the design-system task.
private val LightScheme =
    lightColorScheme(
        primary = Color(0xFF4A5560),
        onPrimary = Color(0xFFFFFFFF),
        surface = Color(0xFFF8F9FA),
        onSurface = Color(0xFF191C1E),
    )

private val DarkScheme =
    darkColorScheme(
        primary = Color(0xFFB4C0CC),
        onPrimary = Color(0xFF1E2A33),
        surface = Color(0xFF111416),
        onSurface = Color(0xFFE1E2E4),
    )

@Composable
fun OllinTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkScheme else LightScheme, content = content)
}

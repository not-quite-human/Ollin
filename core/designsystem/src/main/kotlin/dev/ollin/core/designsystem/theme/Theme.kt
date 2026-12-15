package dev.ollin.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ContrastLevel { STANDARD, MEDIUM, HIGH }

/**
 * Ollin's theme. The fixed graphite palette is the default so the look stays consistent and
 * brand-neutral; dynamic color is opt-in (API 31+). Dark mode always uses pure black surfaces
 * (AMOLED), also with dynamic color.
 */
@Composable
fun OllinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    contrast: ContrastLevel = ContrastLevel.STANDARD,
    content: @Composable () -> Unit,
) {
    val scheme: ColorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context).amoled() else dynamicLightColorScheme(context)
            }

            else -> {
                fixedScheme(darkTheme, contrast)
            }
        }
    val status =
        when {
            darkTheme && contrast == ContrastLevel.HIGH -> DarkHighContrastStatusColors
            darkTheme -> DarkStatusColors
            contrast == ContrastLevel.HIGH -> LightHighContrastStatusColors
            else -> LightStatusColors
        }
    CompositionLocalProvider(LocalStatusColors provides status) {
        MaterialTheme(colorScheme = scheme, typography = OllinTypography, content = content)
    }
}

internal fun fixedScheme(dark: Boolean, contrast: ContrastLevel): ColorScheme =
    when (contrast) {
        ContrastLevel.STANDARD -> if (dark) darkScheme else lightScheme
        ContrastLevel.MEDIUM -> if (dark) darkMediumContrastScheme else lightMediumContrastScheme
        ContrastLevel.HIGH -> if (dark) darkHighContrastScheme else lightHighContrastScheme
    }

/**
 * Pure black base surfaces for AMOLED screens; the container ladder sits just above black so
 * cards, sheets and bars keep a visible edge. Same values as the fixed standard dark scheme.
 */
fun ColorScheme.amoled(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0F1011),
        surfaceContainer = Color(0xFF161718),
        surfaceContainerHigh = Color(0xFF1F2021),
        surfaceContainerHighest = Color(0xFF292A2B),
        surfaceBright = Color(0xFF2F3031),
    )

object OllinTheme {
    val status: StatusColors
        @Composable get() = LocalStatusColors.current
}

package dev.ollin.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import dev.ollin.core.designsystem.theme.ContrastLevel
import dev.ollin.core.designsystem.theme.DarkHighContrastStatusColors
import dev.ollin.core.designsystem.theme.DarkStatusColors
import dev.ollin.core.designsystem.theme.LightHighContrastStatusColors
import dev.ollin.core.designsystem.theme.LightStatusColors
import dev.ollin.core.designsystem.theme.StatusColors
import dev.ollin.core.designsystem.theme.fixedScheme
import org.junit.Test
import kotlin.math.pow
import kotlin.test.assertTrue

/** Text contrast must stay at or above 4.5:1 for every fixed scheme (design rules). */
class ContrastTest {
    private data class Case(val name: String, val scheme: ColorScheme, val status: StatusColors)

    private val cases =
        listOf(
            Case("light/standard", fixedScheme(false, ContrastLevel.STANDARD), LightStatusColors),
            Case("light/medium", fixedScheme(false, ContrastLevel.MEDIUM), LightStatusColors),
            Case("light/high", fixedScheme(false, ContrastLevel.HIGH), LightHighContrastStatusColors),
            Case("dark/standard", fixedScheme(true, ContrastLevel.STANDARD), DarkStatusColors),
            Case("dark/medium", fixedScheme(true, ContrastLevel.MEDIUM), DarkStatusColors),
            Case("dark/high", fixedScheme(true, ContrastLevel.HIGH), DarkHighContrastStatusColors),
        )

    private fun pairs(case: Case): List<Pair<String, Pair<Color, Color>>> {
        val s = case.scheme
        return listOf(
            "onSurface/surface" to (s.onSurface to s.surface),
            "onSurface/surfaceContainerLow" to (s.onSurface to s.surfaceContainerLow),
            "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
            "onSurfaceVariant/surfaceContainerHigh" to (s.onSurfaceVariant to s.surfaceContainerHigh),
            "onPrimary/primary" to (s.onPrimary to s.primary),
            "onError/error" to (s.onError to s.error),
            "error/surface" to (s.error to s.surface),
            "primary/surface" to (s.primary to s.surface),
            "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
            "onTertiaryContainer/tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
            "warning/surface" to (case.status.warning to s.surface),
            "warning/surfaceContainerLow" to (case.status.warning to s.surfaceContainerLow),
        )
    }

    @Test fun `all fixed schemes meet 4_5 to 1 for text colors`() {
        val failures = mutableListOf<String>()
        for (case in cases) {
            for ((label, colors) in pairs(case)) {
                val ratio = contrastRatio(colors.first, colors.second)
                if (ratio < 4.5) failures += "${case.name} $label = ${"%.2f".format(ratio)}"
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }
}

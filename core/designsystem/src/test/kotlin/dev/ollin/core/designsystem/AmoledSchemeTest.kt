package dev.ollin.core.designsystem

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.ollin.core.designsystem.theme.ContrastLevel
import dev.ollin.core.designsystem.theme.amoled
import dev.ollin.core.designsystem.theme.fixedScheme
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Dark mode keeps lit pixels off: base surfaces are pure black on AMOLED screens. */
class AmoledSchemeTest {
    @Test fun `every fixed dark scheme has pure black base surfaces`() {
        for (level in ContrastLevel.entries) {
            val s = fixedScheme(true, level)
            for ((name, color) in listOf(
                "background" to s.background,
                "surface" to s.surface,
                "surfaceDim" to s.surfaceDim,
                "surfaceContainerLowest" to s.surfaceContainerLowest,
            )) {
                assertEquals(Color.Black, color, "$level $name")
            }
            val ladder =
                listOf(s.surfaceContainerLow, s.surfaceContainer, s.surfaceContainerHigh, s.surfaceContainerHighest)
            // Containers stay above black and get lighter step by step, so cards keep an edge.
            val levels = listOf(s.surface) + ladder
            assertTrue(levels.zipWithNext().all { (a, b) -> b.luminance() > a.luminance() }, "$level container ladder")
        }
    }

    @Test fun `amoled turns any scheme's base surfaces black`() {
        val s = lightColorScheme().amoled()
        assertEquals(Color.Black, s.background)
        assertEquals(Color.Black, s.surface)
        assertEquals(Color.Black, s.surfaceContainerLowest)
    }
}

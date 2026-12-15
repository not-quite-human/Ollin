package dev.ollin.app

import org.junit.Test
import java.io.File
import kotlin.math.pow
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The launcher icon stays legible in light mode and on pure black (AMOLED) in dark mode. */
class LauncherIconTest {
    private val res = File("src/main/res")

    @Test fun `night icon background and window are pure black`() {
        assertEquals("#000000", background("values-night"))
        val nightTheme = File(res, "values-night/themes.xml").readText()
        assertTrue(nightTheme.contains("<item name=\"android:windowBackground\">@android:color/black</item>"))
    }

    @Test fun `foreground keeps at least 3 to 1 contrast against its background by day and night`() {
        for ((drawable, values) in listOf("drawable" to "values", "drawable-night" to "values-night")) {
            val bg = background(values)
            val colors = foregroundColors(drawable)
            assertTrue(colors.isNotEmpty(), "$drawable has no colors")
            for (fg in colors) {
                val ratio = contrast(fg, bg)
                assertTrue(ratio >= 3.0, "$drawable $fg on $bg = ${"%.2f".format(ratio)}")
            }
        }
    }

    private fun background(values: String): String =
        Regex("""name="ic_launcher_background">(#[0-9A-Fa-f]{6})<""")
            .find(File(res, "$values/ic_launcher_background.xml").readText())!!
            .groupValues[1]
            .uppercase()

    private fun foregroundColors(drawable: String): List<String> =
        Regex("""android:(?:strokeColor|fillColor)="(#[0-9A-Fa-f]{6})"""")
            .findAll(File(res, "$drawable/ic_launcher_foreground.xml").readText())
            .map { it.groupValues[1].uppercase() }
            .toList()

    private fun contrast(a: String, b: String): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(hex: String): Double {
        val v = hex.removePrefix("#").toLong(16)

        fun channel(shift: Int): Double {
            val c = ((v shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}

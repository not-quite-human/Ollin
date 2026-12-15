package dev.ollin.core.designsystem

import org.junit.Test
import java.awt.Font
import java.io.File
import kotlin.test.assertTrue

/** The bundled Inter must cover every Turkish letter (design rules). */
class InterGlyphTest {
    @Test fun `inter covers turkish letters and digits`() {
        val file = File("src/main/res/font/inter_variable.ttf")
        val font = file.inputStream().use { Font.createFont(Font.TRUETYPE_FONT, it) }
        val missing = "ğĞşŞıİçÇöÖüÜ0123456789".filterNot(font::canDisplay)
        assertTrue(missing.isEmpty(), "Inter is missing glyphs: $missing")
    }
}

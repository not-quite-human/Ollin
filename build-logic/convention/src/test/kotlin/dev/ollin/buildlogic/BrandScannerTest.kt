package dev.ollin.buildlogic

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrandScannerTest {
    @get:Rule val tmp = TemporaryFolder()

    private val limits =
        """
        {"version": 1, "connectors": [
          {"id": "a", "displayName": "Acme Hosting", "nested": {"displayName": "Zeta"}},
          {"id": "b", "displayName": "  "}
        ]}
        """.trimIndent()

    @Test fun `collects every non-blank displayName`() {
        assertEquals(setOf("Acme Hosting", "Zeta"), BrandScanner.displayNames(limits))
    }

    @Test fun `finds names case-insensitively with line numbers`() {
        val strings =
            tmp.newFile("strings.xml").apply {
                writeText(
                    "<resources>\n  <string name=\"x\">Static hosting</string>\n  <string name=\"y\">acme HOSTING app</string>\n</resources>",
                )
            }
        val findings = BrandScanner.scan(BrandScanner.displayNames(limits), listOf(strings))
        assertEquals(1, findings.size)
        assertEquals(3, findings.single().line)
        assertEquals("Acme Hosting", findings.single().name)
    }

    @Test fun `finds names in file names, including snake case`() {
        val icon = tmp.newFile("ic_acme_hosting.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val findings = BrandScanner.scan(setOf("Acme Hosting"), listOf(icon))
        assertTrue(findings.single().inFileName)
    }

    @Test fun `clean files pass`() {
        val clean = tmp.newFile("strings.xml").apply { writeText("<resources><string name=\"a\">Dinamik DNS</string></resources>") }
        assertTrue(BrandScanner.scan(setOf("Acme Hosting", "Zeta"), listOf(clean)).isEmpty())
    }
}

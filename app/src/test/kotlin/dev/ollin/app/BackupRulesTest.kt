package dev.ollin.app

import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

/** Secret stores must never be backed up or transferred (security checklist). */
class BackupRulesTest {
    private val xml = File("src/main/res/xml")

    @Test fun `every backup rule excludes the keyset and the credentials file`() {
        for (name in listOf("backup_rules.xml", "data_extraction_rules.xml")) {
            val text = File(xml, name).readText()
            assertTrue(text.contains("path=\"ollin_keyset.xml\""), "$name keeps the keyset")
            assertTrue(text.contains("path=\"datastore/credentials.preferences_pb\""), "$name keeps credentials")
        }
        val extraction = File(xml, "data_extraction_rules.xml").readText()
        assertTrue(extraction.contains("<cloud-backup>") && extraction.contains("<device-transfer>"))
        assertTrue(Regex("<exclude[^>]+ollin_keyset").findAll(extraction).count() == 2)
    }
}

package dev.ollin.core.limits

import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LimitsParserTest {
    private fun doc(reset: String, version: Int = 1, url: String = "https://example.com/limits") =
        """
        {"version": $version, "generatedAt": "2026-12-15", "connectors": [{
          "id": "serverless.example", "category": "SERVERLESS", "displayName": "Example", "requiresCard": false,
          "urls": {"signUp": "https://example.com/a", "dashboard": "https://example.com/b", "docs": "https://example.com/c"},
          "credential": null,
          "setup": [{"id": "s", "title": {"tr": "a", "en": "a"}, "body": {"tr": "b", "en": "b"}}],
          "limits": [{"key": "requests", "label": {"tr": "a", "en": "a"}, "limit": 10, "unit": "request", "reset": $reset, "source": "API"}],
          "verifiedOn": "2026-12-15", "sourceUrls": ["$url"]
        }]}
        """.trimIndent()

    private fun reset(json: String) =
        LimitsParser
            .parse(doc(json))
            .getOrThrow()
            .connectors
            .single()
            .limits
            .single()
            .reset

    @Test fun `parses every reset rule type`() {
        assertEquals(ResetRule.Daily(ZoneId.of("UTC"), LocalTime.MIDNIGHT), reset("""{"type": "Daily", "zone": "UTC", "time": "00:00"}"""))
        assertEquals(
            ResetRule.Weekly(ZoneId.of("UTC"), DayOfWeek.SUNDAY, LocalTime.MIDNIGHT),
            reset("""{"type": "Weekly", "zone": "UTC", "day": "SUNDAY", "time": "00:00"}"""),
        )
        assertEquals(
            ResetRule.MonthlyCalendar(ZoneId.of("Europe/Istanbul")),
            reset("""{"type": "MonthlyCalendar", "zone": "Europe/Istanbul"}"""),
        )
        assertEquals(ResetRule.Rolling(Duration.ofDays(7)), reset("""{"type": "Rolling", "duration": "P7D"}"""))
        assertEquals(ResetRule.ExpiresAt(Duration.ofDays(30)), reset("""{"type": "ExpiresAt", "afterCreation": "P30D"}"""))
        assertEquals(ResetRule.None, reset("""{"type": "None"}"""))
    }

    @Test fun `rejects offset zones`() {
        assertTrue(LimitsParser.parse(doc("""{"type": "Daily", "zone": "+03:00", "time": "00:00"}""")).isFailure)
    }

    @Test fun `rejects plain http urls`() {
        assertTrue(LimitsParser.parse(doc("""{"type": "None"}""", url = "http://example.com")).isFailure)
    }

    @Test fun `rejects version zero`() {
        assertTrue(LimitsParser.parse(doc("""{"type": "None"}""", version = 0)).isFailure)
    }

    @Test fun `only a higher version replaces the current file`() {
        val v1 = LimitsParser.parse(doc("""{"type": "None"}""", version = 1)).getOrThrow()
        val v2 = LimitsParser.parse(doc("""{"type": "None"}""", version = 2)).getOrThrow()
        assertTrue(LimitsParser.isNewer(v2, v1))
        assertFalse(LimitsParser.isNewer(v1, v1))
        assertFalse(LimitsParser.isNewer(v1, v2))
        assertTrue(LimitsParser.isNewer(v1, null))
    }
}

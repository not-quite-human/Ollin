package dev.ollin.core.limits

import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResetCalculatorTest {
    private val utc = ZoneId.of("UTC")
    private val la = ZoneId.of("America/Los_Angeles")

    private fun at(iso: String): Instant = Instant.parse(iso)

    @Test fun `daily utc resets at next midnight`() {
        val rule = ResetRule.Daily(utc, LocalTime.MIDNIGHT)
        assertEquals(at("2026-12-16T00:00:00Z"), rule.nextReset(at("2026-12-15T05:30:00Z")))
    }

    @Test fun `daily reset exactly at the reset moment moves to the next day`() {
        val rule = ResetRule.Daily(utc, LocalTime.MIDNIGHT)
        assertEquals(at("2026-12-16T00:00:00Z"), rule.nextReset(at("2026-12-15T00:00:00Z")))
    }

    @Test fun `los angeles midnight follows standard time in winter`() {
        val rule = ResetRule.Daily(la, LocalTime.MIDNIGHT)
        // PST = UTC-8
        assertEquals(at("2026-12-16T08:00:00Z"), rule.nextReset(at("2026-12-15T12:00:00Z")))
    }

    @Test fun `los angeles midnight follows daylight time in summer`() {
        val rule = ResetRule.Daily(la, LocalTime.MIDNIGHT)
        // PDT = UTC-7
        assertEquals(at("2026-07-02T07:00:00Z"), rule.nextReset(at("2026-07-01T12:00:00Z")))
    }

    @Test fun `spring forward day is 23 hours long`() {
        // 2026-03-08: clocks jump 02:00 -> 03:00 in Los Angeles.
        val rule = ResetRule.Daily(la, LocalTime.MIDNIGHT)
        val first = rule.nextReset(at("2026-03-07T12:00:00Z"))!!
        val second = rule.nextReset(first)!!
        assertEquals(at("2026-03-08T08:00:00Z"), first)
        assertEquals(Duration.ofHours(23), Duration.between(first, second))
    }

    @Test fun `fall back day is 25 hours long`() {
        // 2026-11-01: clocks fall back 02:00 -> 01:00 in Los Angeles.
        val rule = ResetRule.Daily(la, LocalTime.MIDNIGHT)
        val first = rule.nextReset(at("2026-10-31T12:00:00Z"))!!
        val second = rule.nextReset(first)!!
        assertEquals(Duration.ofHours(25), Duration.between(first, second))
    }

    @Test fun `reset time inside a dst gap shifts forward`() {
        val rule = ResetRule.Daily(la, LocalTime.of(2, 30))
        // 02:30 does not exist on 2026-03-08; java.time moves it to 03:30 PDT = 10:30Z.
        assertEquals(at("2026-03-08T10:30:00Z"), rule.nextReset(at("2026-03-08T08:30:00Z")))
    }

    @Test fun `weekly sunday utc`() {
        val rule = ResetRule.Weekly(utc, DayOfWeek.SUNDAY, LocalTime.MIDNIGHT)
        // 2026-12-15 is a Tuesday.
        assertEquals(at("2026-12-20T00:00:00Z"), rule.nextReset(at("2026-12-15T05:00:00Z")))
        // On Sunday after midnight the next reset is a week later.
        assertEquals(at("2026-12-27T00:00:00Z"), rule.nextReset(at("2026-12-20T00:00:00Z")))
        // Saturday late evening.
        assertEquals(at("2026-12-20T00:00:00Z"), rule.nextReset(at("2026-12-19T23:59:00Z")))
    }

    @Test fun `monthly calendar handles every month length and the year end`() {
        val rule = ResetRule.MonthlyCalendar(utc)
        assertEquals(at("2027-01-01T00:00:00Z"), rule.nextReset(at("2026-12-31T23:59:00Z")))
        assertEquals(at("2026-03-01T00:00:00Z"), rule.nextReset(at("2026-02-28T12:00:00Z")))
        assertEquals(at("2026-05-01T00:00:00Z"), rule.nextReset(at("2026-04-30T12:00:00Z")))
        assertEquals(at("2026-02-01T00:00:00Z"), rule.nextReset(at("2026-01-01T00:00:00Z")))
    }

    @Test fun `monthly calendar in a leap year`() {
        val rule = ResetRule.MonthlyCalendar(utc)
        assertEquals(at("2028-03-01T00:00:00Z"), rule.nextReset(at("2028-02-29T10:00:00Z")))
        assertEquals(at("2028-03-01T00:00:00Z"), rule.nextReset(at("2028-02-28T10:00:00Z")))
    }

    @Test fun `monthly calendar in istanbul is first of month local time`() {
        val rule = ResetRule.MonthlyCalendar(ZoneId.of("Europe/Istanbul"))
        // Istanbul is UTC+3 all year.
        assertEquals(at("2026-12-31T21:00:00Z"), rule.nextReset(at("2026-12-15T05:00:00Z")))
    }

    @Test fun `rolling inactivity counts from last activity`() {
        val rule = ResetRule.Rolling(Duration.ofDays(7))
        assertEquals(at("2026-12-17T10:00:00Z"), rule.nextReset(at("2026-12-15T00:00:00Z"), lastActivity = at("2026-12-10T10:00:00Z")))
        assertNull(rule.nextReset(at("2026-12-15T00:00:00Z")))
    }

    @Test fun `expiry prefers the api value and falls back to creation time`() {
        val rule = ResetRule.ExpiresAt(Duration.ofDays(30))
        val now = at("2026-12-15T00:00:00Z")
        assertEquals(
            at("2026-12-20T00:00:00Z"),
            rule.nextReset(now, expiresAt = at("2026-12-20T00:00:00Z"), createdAt = at("2026-12-01T00:00:00Z")),
        )
        assertEquals(at("2026-12-31T00:00:00Z"), rule.nextReset(now, createdAt = at("2026-12-01T00:00:00Z")))
        assertNull(ResetRule.ExpiresAt().nextReset(now, createdAt = at("2026-12-01T00:00:00Z")))
    }

    @Test fun `expiry in the past is returned as is`() {
        val past = at("2026-12-01T00:00:00Z")
        assertEquals(past, ResetRule.ExpiresAt().nextReset(at("2026-12-15T00:00:00Z"), expiresAt = past))
        assertEquals(0, minutesUntil(at("2026-12-15T00:00:00Z"), past))
    }

    @Test fun `none has no reset`() {
        assertNull(ResetRule.None.nextReset(at("2026-12-15T00:00:00Z")))
    }
}

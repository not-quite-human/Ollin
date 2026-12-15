package dev.ollin.core.limits

import java.time.Instant
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Next moment the quota starts over, strictly after [now]. Calendar rules are computed in the
 * rule's own zone (DST-aware through [ZonedDateTime]); callers display the result in the user's zone.
 *
 * Returns null when the rule has no reset ([ResetRule.None]) or needs data that is missing
 * (no last activity for [ResetRule.Rolling], no expiry or creation time for [ResetRule.ExpiresAt]).
 */
fun ResetRule.nextReset(
    now: Instant,
    lastActivity: Instant? = null,
    expiresAt: Instant? = null,
    createdAt: Instant? = null,
): Instant? =
    when (this) {
        is ResetRule.Daily -> {
            val local = now.atZone(zone)
            val today = ZonedDateTime.of(local.toLocalDate(), time, zone)
            (if (today.toInstant().isAfter(now)) today else ZonedDateTime.of(local.toLocalDate().plusDays(1), time, zone)).toInstant()
        }

        is ResetRule.Weekly -> {
            val local = now.atZone(zone)
            val date = local.toLocalDate().with(TemporalAdjusters.nextOrSame(day))
            val candidate = ZonedDateTime.of(date, time, zone)
            (if (candidate.toInstant().isAfter(now)) candidate else ZonedDateTime.of(date.plusWeeks(1), time, zone)).toInstant()
        }

        is ResetRule.MonthlyCalendar -> {
            val firstOfNext = now.atZone(zone).toLocalDate().with(TemporalAdjusters.firstDayOfNextMonth())
            firstOfNext.atStartOfDay(zone).toInstant()
        }

        is ResetRule.Rolling -> {
            lastActivity?.plus(duration)
        }

        is ResetRule.ExpiresAt -> {
            expiresAt ?: afterCreation?.let { createdAt?.plus(it) }
        }

        ResetRule.None -> {
            null
        }
    }

/** Whole minutes left until [reset], never negative. */
fun minutesUntil(now: Instant, reset: Instant): Long = ChronoUnit.MINUTES.between(now, reset).coerceAtLeast(0)

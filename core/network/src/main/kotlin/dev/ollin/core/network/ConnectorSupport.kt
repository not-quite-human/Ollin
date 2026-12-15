package dev.ollin.core.network

import dev.ollin.core.security.Credentials
import java.time.Instant
import java.time.ZoneOffset

/** A field the connect screen requires; missing or blank means the user must enter it again. */
fun Credentials.required(key: String): String = this[key]?.takeIf { it.isNotBlank() } ?: throw ConnectorError.AuthExpired()

/** First instant of the calendar month containing [now], in UTC (monthly free-tier counters reset in UTC). */
fun startOfUtcMonth(now: Instant): Instant =
    now
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .withDayOfMonth(1)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()

fun startOfUtcDay(now: Instant): Instant =
    now
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()

/** Parses an ISO-8601 timestamp from a response; null when absent or malformed. */
fun parseInstant(text: String?): Instant? = text?.let { runCatching { Instant.parse(it) }.getOrNull() }

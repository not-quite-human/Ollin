package dev.ollin.core.limits

import java.util.Locale

/**
 * Compact countdown text: > 1 day "3 g 4 sa", < 1 day "4 sa 12 dk", < 1 hour "12 dk"
 * (English: "3d 4h", "4h 12m", "12m"). Digits are rendered with tabular figures by the UI.
 */
object Countdown {
    private const val MINUTES_PER_HOUR = 60L
    private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

    fun format(totalMinutes: Long, locale: Locale): String {
        val minutes = totalMinutes.coerceAtLeast(0)
        val days = minutes / MINUTES_PER_DAY
        val hours = (minutes % MINUTES_PER_DAY) / MINUTES_PER_HOUR
        val mins = minutes % MINUTES_PER_HOUR
        val units = if (locale.language == "tr") Units("g", "sa", "dk", " ") else Units("d", "h", "m", "")
        return when {
            days >= 1 -> "$days${units.gap}${units.day} $hours${units.gap}${units.hour}"
            hours >= 1 -> "$hours${units.gap}${units.hour} $mins${units.gap}${units.minute}"
            else -> "$mins${units.gap}${units.minute}"
        }
    }

    private data class Units(val day: String, val hour: String, val minute: String, val gap: String)
}

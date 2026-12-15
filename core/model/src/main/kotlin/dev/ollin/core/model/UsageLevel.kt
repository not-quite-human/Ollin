package dev.ollin.core.model

/** Severity of a usage value. Color is never the only signal: the UI pairs it with an icon and text. */
enum class UsageLevel {
    NORMAL,
    WARNING,
    CRITICAL,
    UNKNOWN,
    ;

    companion object {
        const val WARNING_PERCENT = 80.0
        const val CRITICAL_PERCENT = 95.0

        fun of(percent: Double?): UsageLevel =
            when {
                percent == null || percent.isNaN() -> UNKNOWN
                percent >= CRITICAL_PERCENT -> CRITICAL
                percent >= WARNING_PERCENT -> WARNING
                else -> NORMAL
            }
    }
}

/** Usage as a percentage of [limit], or null when either side is unknown or the limit is zero. */
fun usagePercent(value: Double?, limit: Double?): Double? {
    if (value == null || limit == null || limit <= 0.0) return null
    return value / limit * 100.0
}

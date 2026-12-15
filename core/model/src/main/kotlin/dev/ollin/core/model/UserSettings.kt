package dev.ollin.core.model

import java.time.ZoneId

enum class Contrast { STANDARD, MEDIUM, HIGH }

/** Non-secret user preferences. Secrets never live here. */
data class UserSettings(
    val zone: ZoneId = DEFAULT_ZONE,
    val refreshHours: Int = DEFAULT_REFRESH_HOURS,
    val dynamicColor: Boolean = false,
    val contrast: Contrast = Contrast.STANDARD,
    val biometricLock: Boolean = false,
    /** Off until the user turns it on (and grants the permission on Android 13+). */
    val alerts: Boolean = false,
    /** null = the built-in default URL. */
    val limitsUrl: String? = null,
) {
    companion object {
        val DEFAULT_ZONE: ZoneId = ZoneId.of("Europe/Istanbul")
        const val DEFAULT_REFRESH_HOURS = 6
        val REFRESH_CHOICES = listOf(1, 6, 12, 24)
    }
}

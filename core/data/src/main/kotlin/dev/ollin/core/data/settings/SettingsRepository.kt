package dev.ollin.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.ollin.core.model.Contrast
import dev.ollin.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DateTimeException
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

interface SettingsRepository {
    val settings: Flow<UserSettings>

    suspend fun setZone(zone: ZoneId)

    suspend fun setRefreshHours(hours: Int)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setContrast(contrast: Contrast)

    suspend fun setBiometricLock(enabled: Boolean)

    suspend fun setAlerts(enabled: Boolean)

    suspend fun setLimitsUrl(url: String?)

    suspend fun clear()
}

@Singleton
class DataStoreSettingsRepository
    @Inject
    constructor(
        private val store: DataStore<Preferences>,
    ) : SettingsRepository {
        override val settings: Flow<UserSettings> = store.data.map { it.toSettings() }

        override suspend fun setZone(zone: ZoneId) = edit { it[Keys.zone] = zone.id }

        override suspend fun setRefreshHours(hours: Int) {
            require(hours in UserSettings.REFRESH_CHOICES) { "Unsupported refresh interval: $hours" }
            edit { it[Keys.refreshHours] = hours }
        }

        override suspend fun setDynamicColor(enabled: Boolean) = edit { it[Keys.dynamicColor] = enabled }

        override suspend fun setContrast(contrast: Contrast) = edit { it[Keys.contrast] = contrast.name }

        override suspend fun setBiometricLock(enabled: Boolean) = edit { it[Keys.biometricLock] = enabled }

        override suspend fun setAlerts(enabled: Boolean) = edit { it[Keys.alerts] = enabled }

        override suspend fun setLimitsUrl(url: String?) {
            val trimmed = url?.trim().orEmpty()
            require(trimmed.isEmpty() || trimmed.startsWith("https://")) { "Limits URL must be https" }
            edit { if (trimmed.isEmpty()) it.remove(Keys.limitsUrl) else it[Keys.limitsUrl] = trimmed }
        }

        override suspend fun clear() = edit { it.clear() }

        private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
            store.edit(block)
        }

        private object Keys {
            val zone = stringPreferencesKey("zone")
            val refreshHours = intPreferencesKey("refresh_hours")
            val dynamicColor = booleanPreferencesKey("dynamic_color")
            val contrast = stringPreferencesKey("contrast")
            val biometricLock = booleanPreferencesKey("biometric_lock")
            val alerts = booleanPreferencesKey("alerts")
            val limitsUrl = stringPreferencesKey("limits_url")
        }

        private fun Preferences.toSettings() =
            UserSettings(
                zone = this[Keys.zone]?.let { id -> runCatching { ZoneId.of(id) }.getOrNull() } ?: UserSettings.DEFAULT_ZONE,
                refreshHours = this[Keys.refreshHours]?.takeIf { it in UserSettings.REFRESH_CHOICES } ?: UserSettings.DEFAULT_REFRESH_HOURS,
                dynamicColor = this[Keys.dynamicColor] ?: false,
                contrast = this[Keys.contrast]?.let { name -> Contrast.entries.firstOrNull { it.name == name } } ?: Contrast.STANDARD,
                biometricLock = this[Keys.biometricLock] ?: false,
                alerts = this[Keys.alerts] ?: false,
                limitsUrl = this[Keys.limitsUrl],
            )
    }

/** Zone ids offered in Settings: every IANA region id, sorted. */
fun availableZones(): List<ZoneId> =
    ZoneId
        .getAvailableZoneIds()
        .filter { it.contains('/') && !it.startsWith("Etc/") && !it.startsWith("SystemV/") }
        .sorted()
        .mapNotNull { id ->
            try {
                ZoneId.of(id)
            } catch (_: DateTimeException) {
                null
            }
        }

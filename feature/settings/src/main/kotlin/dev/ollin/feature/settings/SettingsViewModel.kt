package dev.ollin.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.data.wipe.DataWiper
import dev.ollin.core.model.Contrast
import dev.ollin.core.model.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val repository: SettingsRepository,
        private val wiper: DataWiper,
    ) : ViewModel() {
        val settings: StateFlow<UserSettings> =
            repository.settings
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserSettings())

        fun setZone(zone: ZoneId) = launch { repository.setZone(zone) }

        fun setRefreshHours(hours: Int) = launch { repository.setRefreshHours(hours) }

        fun setDynamicColor(enabled: Boolean) = launch { repository.setDynamicColor(enabled) }

        fun setContrast(contrast: Contrast) = launch { repository.setContrast(contrast) }

        fun setBiometricLock(enabled: Boolean) = launch { repository.setBiometricLock(enabled) }

        fun setAlerts(enabled: Boolean) = launch { repository.setAlerts(enabled) }

        /** Returns false when the URL is not https; the screen shows an error then. */
        fun setLimitsUrl(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("https://")) return false
            launch { repository.setLimitsUrl(trimmed.ifEmpty { null }) }
            return true
        }

        /** "Tüm verileri sil": Room, DataStore, credentials and the Keystore key. */
        fun wipeAll(onDone: () -> Unit) {
            viewModelScope.launch {
                wiper.wipeAll()
                onDone()
            }
        }

        private fun launch(block: suspend () -> Unit) {
            viewModelScope.launch { block() }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

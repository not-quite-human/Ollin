package dev.ollin.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.data.usage.UsageItem
import dev.ollin.core.data.usage.buildUsageItems
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data object Empty : DashboardUiState

    data class Content(val items: List<UsageItem>, val zone: ZoneId, val now: Instant) : DashboardUiState
}

@HiltViewModel
class DashboardViewModel
    @Inject
    constructor(
        private val connections: ConnectionRepository,
        limits: LimitsRepository,
        settings: SettingsRepository,
        clock: Clock,
    ) : ViewModel() {
        // Countdowns change at most once a minute (design rules); no faster ticking.
        private val minuteTicker =
            flow {
                while (true) {
                    emit(clock.instant())
                    delay(TICK_MS)
                }
            }

        val state: StateFlow<DashboardUiState> =
            combine(
                connections.connections,
                limits.config,
                settings.settings,
                minuteTicker,
            ) { list, config, userSettings, now ->
                if (list.isEmpty()) {
                    DashboardUiState.Empty
                } else {
                    DashboardUiState.Content(buildUsageItems(list, config, now), userSettings.zone, now)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardUiState.Loading)

        fun delete(connectionId: Long) {
            viewModelScope.launch { connections.delete(connectionId) }
        }

        private companion object {
            const val TICK_MS = 60_000L
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

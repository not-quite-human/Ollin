package dev.ollin.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.refresh.UsageRefresher
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.data.usage.MetricValue
import dev.ollin.core.data.usage.MetricsRepository
import dev.ollin.core.data.usage.UsageItem
import dev.ollin.core.data.usage.buildUsageItems
import dev.ollin.core.limits.LimitsConfig
import dev.ollin.core.model.Category
import dev.ollin.core.model.Connection
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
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

/** A connection without usage cards, with its category for the label. */
data class OtherConnection(val connection: Connection, val category: Category)

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data object Empty : DashboardUiState

    data class Content(
        val items: List<UsageItem>,
        val zone: ZoneId,
        val now: Instant,
        val refreshing: Boolean = false,
        /** Oldest successful refresh across connections; null when one has never refreshed. */
        val lastRefresh: Instant? = null,
        /** Connections whose category has no tracked limit (e.g. dynamic DNS): shown for their actions. */
        val otherConnections: List<OtherConnection> = emptyList(),
    ) : DashboardUiState
}

@HiltViewModel
class DashboardViewModel
    @Inject
    constructor(
        private val connections: ConnectionRepository,
        limits: LimitsRepository,
        settings: SettingsRepository,
        metrics: MetricsRepository,
        private val refresher: UsageRefresher,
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

        private val refreshing = MutableStateFlow(false)

        private val base =
            combine(connections.connections, limits.config, settings.settings, metrics.values) { list, config, userSettings, values ->
                Base(list, config, userSettings.zone, values)
            }

        val state: StateFlow<DashboardUiState> =
            combine(base, minuteTicker, refreshing) { b, now, isRefreshing ->
                if (b.connections.isEmpty()) {
                    DashboardUiState.Empty
                } else {
                    DashboardUiState.Content(
                        items = buildUsageItems(b.connections, b.config, now, b.values),
                        zone = b.zone,
                        now = now,
                        refreshing = isRefreshing,
                        lastRefresh = oldestRefresh(b.connections),
                        otherConnections =
                            b.connections.mapNotNull { c ->
                                b.config
                                    .connector(c.connectorId)
                                    ?.takeIf { it.limits.isEmpty() }
                                    ?.let { OtherConnection(c, it.category) }
                            },
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardUiState.Loading)

        /** Manual refresh (pull or button). Read-only calls only; results land in Room. */
        fun refresh() {
            if (refreshing.value) return
            viewModelScope.launch {
                refreshing.value = true
                try {
                    refresher.refreshAll()
                } finally {
                    refreshing.value = false
                }
            }
        }

        fun delete(connectionId: Long) {
            viewModelScope.launch { connections.delete(connectionId) }
        }

        private fun oldestRefresh(list: List<Connection>): Instant? {
            val times = list.map { it.lastRefreshAt }
            return if (null in times) null else times.filterNotNull().minOrNull()
        }

        private data class Base(
            val connections: List<Connection>,
            val config: LimitsConfig,
            val zone: ZoneId,
            val values: Map<Pair<Long, String>, MetricValue>,
        )

        private companion object {
            const val TICK_MS = 60_000L
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

package dev.ollin.feature.setup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.limits.ConnectorConfig
import dev.ollin.core.model.Category
import dev.ollin.core.model.ConnectorId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
class AddConnectionViewModel
    @Inject
    constructor(limits: LimitsRepository) : ViewModel() {
        /** Connectors grouped by category, in the category enum's order. */
        val groups: StateFlow<Map<Category, List<ConnectorConfig>>> =
            limits.config
                .map { config -> config.connectors.groupBy { it.category }.toSortedMap(compareBy { it.ordinal }) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())
    }

data class SetupUiState(val connector: ConnectorConfig?, val progress: Map<String, Boolean>)

@HiltViewModel
class SetupGuideViewModel
    @Inject
    constructor(
        savedState: SavedStateHandle,
        limits: LimitsRepository,
        private val connections: ConnectionRepository,
    ) : ViewModel() {
        private val connectorId = ConnectorId(savedState.toRoute<SetupGuideDestination>().connectorId)

        val state: StateFlow<SetupUiState> =
            combine(limits.config, connections.setupProgress(connectorId)) { config, progress ->
                SetupUiState(config.connector(connectorId), progress)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SetupUiState(null, emptyMap()))

        fun setStepDone(stepId: String, done: Boolean) {
            viewModelScope.launch { connections.setStepDone(connectorId, stepId, done) }
        }

        fun addConnection(nickname: String, onAdded: (Long) -> Unit) {
            if (nickname.isBlank()) return
            viewModelScope.launch { onAdded(connections.add(connectorId, nickname)) }
        }
    }

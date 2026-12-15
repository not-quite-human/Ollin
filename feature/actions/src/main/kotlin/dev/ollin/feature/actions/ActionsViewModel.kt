package dev.ollin.feature.actions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.connector.ConnectorRegistry
import dev.ollin.core.model.Connection
import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ActionOutcome
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.ServiceResource
import dev.ollin.core.security.CredentialStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** An action the user picked and still has to confirm. */
data class PendingAction(val resource: ServiceResource, val action: ActionKind)

sealed interface ActionResult {
    data class Success(val action: ActionKind, val outcome: ActionOutcome, val resourceLabel: String) : ActionResult

    data class Failure(val action: ActionKind, val error: ConnectorError) : ActionResult
}

sealed interface ResourcesState {
    data object Loading : ResourcesState

    data object NoCredentials : ResourcesState

    data class Loaded(val resources: List<ServiceResource>) : ResourcesState

    data class Failed(val error: ConnectorError) : ResourcesState
}

data class ActionsUiState(
    val connection: Connection? = null,
    val resources: ResourcesState = ResourcesState.Loading,
    val pending: PendingAction? = null,
    val running: Boolean = false,
    val result: ActionResult? = null,
)

@HiltViewModel
class ActionsViewModel
    @Inject
    constructor(
        savedState: SavedStateHandle,
        private val connections: ConnectionRepository,
        private val credentials: CredentialStore,
        private val registry: ConnectorRegistry,
    ) : ViewModel() {
        private val connectionId = savedState.toRoute<ActionsDestination>().connectionId
        private val _state = MutableStateFlow(ActionsUiState())
        val state: StateFlow<ActionsUiState> = _state.asStateFlow()

        init {
            load()
        }

        fun load() =
            viewModelScope.launch {
                _state.update { it.copy(resources = ResourcesState.Loading) }
                val connection = connections.connection(connectionId).filterNotNull().first()
                _state.update { it.copy(connection = connection) }
                val secret = credentials.load(connectionId)
                if (secret == null) {
                    _state.update { it.copy(resources = ResourcesState.NoCredentials) }
                    return@launch
                }
                val result = registry.resources(connection.connectorId, secret)
                _state.update {
                    it.copy(
                        resources =
                            result.fold(
                                onSuccess = { list -> ResourcesState.Loaded(list) },
                                onFailure = { e -> ResourcesState.Failed(e as? ConnectorError ?: ConnectorError.Unexpected("unexpected")) },
                            ),
                    )
                }
            }

        /** Step 1: the user picked an action. Nothing is sent until [confirm]. */
        fun request(
            resource: ServiceResource,
            action: ActionKind,
        ) = _state.update { it.copy(pending = PendingAction(resource, action), result = null) }

        fun dismiss() = _state.update { it.copy(pending = null) }

        fun clearResult() = _state.update { it.copy(result = null) }

        /** Step 2: confirmed in the dialog. */
        fun confirm() =
            viewModelScope.launch {
                val current = _state.value
                val pending = current.pending ?: return@launch
                val connection = current.connection ?: return@launch
                _state.update { it.copy(pending = null, running = true) }
                val secret = credentials.load(connectionId)
                val result =
                    if (secret == null) {
                        Result.failure(ConnectorError.AuthExpired())
                    } else {
                        registry.perform(connection.connectorId, secret, pending.resource.id, pending.action)
                    }
                val actionResult =
                    result.fold(
                        onSuccess = { ActionResult.Success(pending.action, it, pending.resource.label) },
                        onFailure = {
                            ActionResult.Failure(
                                pending.action,
                                it as? ConnectorError ?: ConnectorError.Unexpected("unexpected"),
                            )
                        },
                    )
                _state.update { it.copy(running = false, result = actionResult) }
                if (result.isSuccess) load()
            }
    }

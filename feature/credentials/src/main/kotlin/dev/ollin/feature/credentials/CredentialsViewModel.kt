package dev.ollin.feature.credentials

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.connector.ConnectorError
import dev.ollin.core.data.connector.ConnectorRegistry
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.limits.ConnectorConfig
import dev.ollin.core.model.Connection
import dev.ollin.core.security.CredentialStore
import dev.ollin.core.security.Credentials
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface TestStatus {
    data object Idle : TestStatus

    data object Running : TestStatus

    data class Ok(val account: String?) : TestStatus

    data class Failed(val error: ConnectorError) : TestStatus
}

data class CredentialsUiState(
    val connection: Connection? = null,
    val connector: ConnectorConfig? = null,
    val values: Map<String, String> = emptyMap(),
    val hasSaved: Boolean = false,
    val biometricLock: Boolean = false,
    val test: TestStatus = TestStatus.Idle,
    val justSaved: Boolean = false,
)

@HiltViewModel
class CredentialsViewModel
    @Inject
    constructor(
        savedState: SavedStateHandle,
        connections: ConnectionRepository,
        limits: LimitsRepository,
        settings: SettingsRepository,
        private val store: CredentialStore,
        private val registry: ConnectorRegistry,
    ) : ViewModel() {
        private val connectionId = savedState.toRoute<CredentialsDestination>().connectionId
        private val _state = MutableStateFlow(CredentialsUiState())
        val state: StateFlow<CredentialsUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                combine(connections.connection(connectionId), limits.config, settings.settings) { c, config, s ->
                    Triple(c, c?.let { config.connector(it.connectorId) }, s.biometricLock)
                }.collect { (connection, connector, lock) ->
                    _state.update { it.copy(connection = connection, connector = connector, biometricLock = lock) }
                }
            }
            viewModelScope.launch {
                val saved = store.load(connectionId)
                _state.update { it.copy(values = saved?.values.orEmpty(), hasSaved = saved != null) }
            }
        }

        fun onValueChange(key: String, value: String) =
            _state.update { it.copy(values = it.values + (key to value.trim()), test = TestStatus.Idle, justSaved = false) }

        fun save() =
            viewModelScope.launch {
                val values = currentValues() ?: return@launch
                store.save(connectionId, Credentials(values))
                _state.update { it.copy(hasSaved = true, justSaved = true) }
            }

        /** Only on explicit tap: validation may cost quota on some services. */
        fun test() =
            viewModelScope.launch {
                val connector = _state.value.connector ?: return@launch
                val values = currentValues() ?: return@launch
                _state.update { it.copy(test = TestStatus.Running) }
                val result = registry.validate(connector.connectorId, Credentials(values))
                _state.update {
                    it.copy(
                        test =
                            result.fold(
                                onSuccess = { info -> TestStatus.Ok(info.label) },
                                onFailure = { e ->
                                    TestStatus.Failed(e as? ConnectorError ?: ConnectorError.Unexpected(e::class.simpleName.orEmpty()))
                                },
                            ),
                    )
                }
            }

        fun delete() =
            viewModelScope.launch {
                store.delete(connectionId)
                _state.update { it.copy(values = emptyMap(), hasSaved = false, test = TestStatus.Idle) }
            }

        private suspend fun currentValues(): Map<String, String>? {
            val spec = _state.value.connector?.credential ?: return null
            val values = _state.value.values
            return if (spec.fields.all { !values[it.key].isNullOrBlank() }) {
                spec.fields.associate {
                    it.key to
                        values.getValue(
                            it.key,
                        )
                }
            } else {
                null
            }
        }
    }

package dev.ollin.core.data.connector

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.ActionKind
import dev.ollin.core.network.ActionOutcome
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.network.ServiceResource
import dev.ollin.core.security.Credentials

/** Looks up the connector for a config id. */
class ConnectorRegistry(private val connectors: Set<Connector>) {
    fun find(id: ConnectorId): Connector? = connectors.firstOrNull { id in it.ids }

    suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
        find(id)?.validate(id, credentials) ?: Result.failure(ConnectorError.NotAvailable())

    suspend fun resources(id: ConnectorId, credentials: Credentials): Result<List<ServiceResource>> =
        find(id)?.resources(id, credentials) ?: Result.success(emptyList())

    suspend fun perform(id: ConnectorId, credentials: Credentials, resourceId: String, action: ActionKind): Result<ActionOutcome> =
        find(id)?.perform(id, credentials, resourceId, action) ?: Result.failure(ConnectorError.NotAvailable())
}

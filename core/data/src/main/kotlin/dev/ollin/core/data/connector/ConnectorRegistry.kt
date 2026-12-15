package dev.ollin.core.data.connector

import dev.ollin.core.model.ConnectorId
import dev.ollin.core.network.AccountInfo
import dev.ollin.core.network.Connector
import dev.ollin.core.network.ConnectorError
import dev.ollin.core.security.Credentials

/** Looks up the connector for a config id. */
class ConnectorRegistry(private val connectors: Set<Connector>) {
    fun find(id: ConnectorId): Connector? = connectors.firstOrNull { id in it.ids }

    suspend fun validate(id: ConnectorId, credentials: Credentials): Result<AccountInfo> =
        find(id)?.validate(id, credentials) ?: Result.failure(ConnectorError.NotAvailable())
}

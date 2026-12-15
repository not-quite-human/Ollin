package dev.ollin.core.model

import java.time.Instant

/** A connected service account, shown by its [nickname], never by the service's name. */
data class Connection(
    val id: Long,
    val connectorId: ConnectorId,
    val nickname: String,
    val createdAt: Instant,
    val lastRefreshAt: Instant? = null,
    /** Code of the last refresh failure ([ConnectorError] message), null after a success. */
    val lastError: String? = null,
)

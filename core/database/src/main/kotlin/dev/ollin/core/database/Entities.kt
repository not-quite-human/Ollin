package dev.ollin.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A service account the user added. Credentials are never stored here (see :core:security). */
@Entity(tableName = "connections", indices = [Index("connectorId")])
data class ConnectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val connectorId: String,
    val nickname: String,
    val createdAt: Long,
    val lastRefreshAt: Long? = null,
    val lastError: String? = null,
)

/** Which setup-guide steps the user ticked, per connector. */
@Entity(tableName = "setup_progress", primaryKeys = ["connectorId", "stepId"])
data class SetupProgressEntity(
    val connectorId: String,
    val stepId: String,
    val done: Boolean,
)

/** Latest reading of one limit key for one connection. Replaced on every successful refresh. */
@Entity(tableName = "metrics", primaryKeys = ["connectionId", "key"])
data class MetricEntity(
    val connectionId: Long,
    val key: String,
    val value: Double?,
    val source: String,
    val resourceLabel: String?,
    val lastActivity: Long?,
    val expiresAt: Long?,
    val createdAt: Long?,
    val resetAt: Long?,
    val fetchedAt: Long,
)

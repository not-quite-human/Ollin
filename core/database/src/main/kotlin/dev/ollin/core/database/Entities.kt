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

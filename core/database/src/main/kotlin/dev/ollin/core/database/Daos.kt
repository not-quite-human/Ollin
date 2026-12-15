package dev.ollin.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ConnectionDao {
    @Query("SELECT * FROM connections ORDER BY createdAt")
    fun observeAll(): Flow<List<ConnectionEntity>>

    @Query("SELECT * FROM connections WHERE id = :id")
    fun observe(id: Long): Flow<ConnectionEntity?>

    @Insert
    suspend fun insert(connection: ConnectionEntity): Long

    @Query("UPDATE connections SET nickname = :nickname WHERE id = :id")
    suspend fun rename(id: Long, nickname: String)

    @Query("DELETE FROM connections WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE connections SET lastRefreshAt = :at, lastError = :error WHERE id = :id")
    suspend fun setRefreshResult(id: Long, at: Long, error: String?)

    @Query("UPDATE connections SET lastError = :error WHERE id = :id")
    suspend fun setError(id: Long, error: String?)
}

@Dao
interface MetricDao {
    @Query("SELECT * FROM metrics")
    fun observeAll(): Flow<List<MetricEntity>>

    @Query("DELETE FROM metrics WHERE connectionId = :connectionId")
    suspend fun deleteFor(connectionId: Long)

    @Upsert
    suspend fun upsert(metrics: List<MetricEntity>)

    /** Readings of one connection are replaced as a whole, so a key the service stopped reporting disappears. */
    @Transaction
    suspend fun replace(connectionId: Long, metrics: List<MetricEntity>) {
        deleteFor(connectionId)
        upsert(metrics)
    }
}

@Dao
interface SetupProgressDao {
    @Query("SELECT * FROM setup_progress WHERE connectorId = :connectorId")
    fun observe(connectorId: String): Flow<List<SetupProgressEntity>>

    @Upsert
    suspend fun upsert(progress: SetupProgressEntity)
}

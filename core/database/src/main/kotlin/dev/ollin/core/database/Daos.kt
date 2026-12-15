package dev.ollin.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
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
}

@Dao
interface SetupProgressDao {
    @Query("SELECT * FROM setup_progress WHERE connectorId = :connectorId")
    fun observe(connectorId: String): Flow<List<SetupProgressEntity>>

    @Upsert
    suspend fun upsert(progress: SetupProgressEntity)
}

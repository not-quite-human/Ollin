package dev.ollin.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ConnectionEntity::class, SetupProgressEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class OllinDatabase : RoomDatabase() {
    abstract fun connectionDao(): ConnectionDao

    abstract fun setupProgressDao(): SetupProgressDao
}

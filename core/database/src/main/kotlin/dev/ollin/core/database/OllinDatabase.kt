package dev.ollin.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ConnectionEntity::class, SetupProgressEntity::class, MetricEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class OllinDatabase : RoomDatabase() {
    abstract fun connectionDao(): ConnectionDao

    abstract fun setupProgressDao(): SetupProgressDao

    abstract fun metricDao(): MetricDao
}

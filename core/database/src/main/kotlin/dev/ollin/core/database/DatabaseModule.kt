package dev.ollin.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    const val NAME = "ollin.db"

    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): OllinDatabase =
        Room.databaseBuilder(context, OllinDatabase::class.java, NAME).build()

    @Provides fun connectionDao(db: OllinDatabase) = db.connectionDao()

    @Provides fun setupProgressDao(db: OllinDatabase) = db.setupProgressDao()

    @Provides fun metricDao(db: OllinDatabase) = db.metricDao()
}

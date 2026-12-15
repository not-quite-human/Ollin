package dev.ollin.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.connections.RoomConnectionRepository
import dev.ollin.core.data.limits.AssetLimitsRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.settings.DataStoreSettingsRepository
import dev.ollin.core.data.settings.SettingsRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    abstract fun settingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun limitsRepository(impl: AssetLimitsRepository): LimitsRepository

    @Binds
    abstract fun connectionRepository(impl: RoomConnectionRepository): ConnectionRepository

    companion object {
        @Provides
        @Singleton
        fun clock(): Clock = Clock.systemUTC()

        @Provides
        @Singleton
        fun settingsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
    }
}

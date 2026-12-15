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
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds
import dev.ollin.core.data.alerts.AlertChecker
import dev.ollin.core.data.alerts.AlertLog
import dev.ollin.core.data.alerts.DataStoreAlertLog
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.connections.RoomConnectionRepository
import dev.ollin.core.data.connector.ConnectorRegistry
import dev.ollin.core.data.limits.AssetLimitsRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.limits.LimitsStore
import dev.ollin.core.data.refresh.RefreshListener
import dev.ollin.core.data.settings.DataStoreSettingsRepository
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.network.Connector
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
    abstract fun limitsStore(impl: AssetLimitsRepository): LimitsStore

    @Binds
    abstract fun connectionRepository(impl: RoomConnectionRepository): ConnectionRepository

    @Multibinds
    abstract fun connectors(): Set<Connector>

    @Multibinds
    abstract fun refreshListeners(): Set<RefreshListener>

    @Binds
    @IntoSet
    abstract fun alertChecker(impl: AlertChecker): RefreshListener

    @Binds
    abstract fun alertLog(impl: DataStoreAlertLog): AlertLog

    companion object {
        @Provides
        fun connectorRegistry(connectors: Set<@JvmSuppressWildcards Connector>) = ConnectorRegistry(connectors)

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

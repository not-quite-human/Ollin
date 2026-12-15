package dev.ollin.connector.supabase

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dev.ollin.core.network.Connector

@Module
@InstallIn(SingletonComponent::class)
abstract class SupabaseModule {
    @Binds
    @IntoSet
    abstract fun connector(impl: SupabaseConnector): Connector
}

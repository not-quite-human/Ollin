package dev.ollin.connector.neon

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dev.ollin.core.network.Connector

@Module
@InstallIn(SingletonComponent::class)
abstract class NeonModule {
    @Binds
    @IntoSet
    abstract fun connector(impl: NeonConnector): Connector
}

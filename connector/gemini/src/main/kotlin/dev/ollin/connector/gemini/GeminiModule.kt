package dev.ollin.connector.gemini

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dev.ollin.core.network.Connector

@Module
@InstallIn(SingletonComponent::class)
abstract class GeminiModule {
    @Binds
    @IntoSet
    abstract fun connector(impl: GeminiConnector): Connector
}

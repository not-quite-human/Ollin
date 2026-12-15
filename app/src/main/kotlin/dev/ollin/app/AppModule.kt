package dev.ollin.app

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.ollin.core.data.limits.DefaultLimitsUrl

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @DefaultLimitsUrl
    fun defaultLimitsUrl(): String = BuildConfig.LIMITS_URL
}

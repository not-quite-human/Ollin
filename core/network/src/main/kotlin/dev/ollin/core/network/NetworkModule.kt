package dev.ollin.core.network

import android.util.Log
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun httpClient(): HttpClient {
        val log: ((String) -> Unit)? = if (BuildConfig.DEBUG) ({ Log.d("OllinHttp", it) }) else null
        return HttpClients.create(OkHttp.create(), log)
    }
}

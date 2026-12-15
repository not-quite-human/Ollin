package dev.ollin.core.data.limits

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.ollin.core.limits.LimitsConfig
import dev.ollin.core.limits.LimitsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface LimitsRepository {
    /** The limits file in use: the bundled copy, or a newer validated remote copy. */
    val config: Flow<LimitsConfig>
}

/** Reads the copy that `copyLimitsToAssets` bundled at build time. Works fully offline. */
@Singleton
class AssetLimitsRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : LimitsRepository {
        @Volatile private var cached: LimitsConfig? = null

        override val config: Flow<LimitsConfig> = flow { emit(cached ?: load().also { cached = it }) }

        private suspend fun load(): LimitsConfig =
            withContext(Dispatchers.IO) {
                val text =
                    context.assets
                        .open(ASSET)
                        .bufferedReader()
                        .use { it.readText() }
                // The bundled file is tested in CI (:core:limits RealLimitsFileTest); failing here is a build bug.
                LimitsParser.parse(text).getOrThrow()
            }

        companion object {
            const val ASSET = "limits.json"
        }
    }

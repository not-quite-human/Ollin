package dev.ollin.core.data.limits

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.ollin.core.limits.LimitsConfig
import dev.ollin.core.limits.LimitsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

interface LimitsRepository {
    /** The limits file in use: the bundled copy, or a newer validated remote copy. */
    val config: Flow<LimitsConfig>
}

/** Where a downloaded limits file is kept; split out so the updater can be tested without Android. */
interface LimitsStore {
    suspend fun etag(): String?

    /** Stores [text] if it is valid and newer than what is in use. Returns true when it was taken. */
    suspend fun accept(text: String, etag: String?): Boolean
}

/**
 * Starts from the copy that `copyLimitsToAssets` bundled at build time, so it works fully
 * offline. A downloaded copy replaces it only after it parses and has a higher `version`.
 */
@Singleton
class AssetLimitsRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : LimitsRepository,
        LimitsStore {
        private val state = MutableStateFlow<LimitsConfig?>(null)
        private val mutex = Mutex()
        private val dir get() = File(context.filesDir, DIR)

        override val config: Flow<LimitsConfig> = state.onStart { ensureLoaded() }.filterNotNull()

        override suspend fun accept(text: String, etag: String?): Boolean {
            val candidate = LimitsParser.parse(text).getOrNull() ?: return false
            return mutex.withLock {
                val current = state.value ?: loadBest()
                if (!LimitsParser.isNewer(candidate, current)) {
                    etag?.let { writeEtag(it) }
                    return@withLock false
                }
                withContext(Dispatchers.IO) {
                    dir.mkdirs()
                    File(dir, REMOTE).writeText(text)
                }
                etag?.let { writeEtag(it) }
                state.value = candidate
                true
            }
        }

        override suspend fun etag(): String? = withContext(Dispatchers.IO) { File(dir, ETAG).takeIf { it.exists() }?.readText()?.trim() }

        private suspend fun ensureLoaded() {
            if (state.value != null) return
            mutex.withLock { if (state.value == null) state.value = loadBest() }
        }

        private suspend fun loadBest(): LimitsConfig =
            withContext(Dispatchers.IO) {
                val bundledText =
                    context.assets
                        .open(ASSET)
                        .bufferedReader()
                        .use { it.readText() }
                // The bundled file is tested in CI (:core:limits RealLimitsFileTest); failing here is a build bug.
                val bundled = LimitsParser.parse(bundledText).getOrThrow()
                val remote =
                    File(dir, REMOTE)
                        .takeIf { it.exists() }
                        ?.readText()
                        ?.let { LimitsParser.parse(it).getOrNull() }
                if (remote != null && LimitsParser.isNewer(remote, bundled)) remote else bundled
            }

        private suspend fun writeEtag(etag: String) =
            withContext(Dispatchers.IO) {
                dir.mkdirs()
                File(dir, ETAG).writeText(etag)
            }

        companion object {
            const val ASSET = "limits.json"
            private const val DIR = "limits"
            private const val REMOTE = "remote.json"
            private const val ETAG = "remote.etag"
        }
    }

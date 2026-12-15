package dev.ollin.core.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

/** Credential values of one connection, keyed by the field keys from limits.json. */
@JvmInline
value class Credentials(val values: Map<String, String>) {
    operator fun get(key: String): String? = values[key]

    /** Never print secrets, even by accident. */
    override fun toString(): String = "Credentials(${values.keys.joinToString()})"
}

interface CredentialStore {
    suspend fun save(connectionId: Long, credentials: Credentials)

    suspend fun load(connectionId: Long): Credentials?

    fun hasCredentials(connectionId: Long): Flow<Boolean>

    suspend fun delete(connectionId: Long)

    /** Deletes every credential and the encryption key ("Tüm verileri sil"). */
    suspend fun wipe()
}

/**
 * Encrypted blobs in a dedicated DataStore file (excluded from backup and device transfer).
 * The connection id is bound as associated data, so a blob can't be replayed for another connection.
 */
@Singleton
class EncryptedCredentialStore
    @Inject
    constructor(
        @CredentialsDataStore private val store: DataStore<Preferences>,
        private val cipher: SecretCipher,
    ) : CredentialStore {
        private val json = Json

        override suspend fun save(connectionId: Long, credentials: Credentials) {
            val plain = json.encodeToString(MAP_SERIALIZER, credentials.values).encodeToByteArray()
            val sealed = cipher.encrypt(plain, ad(connectionId))
            plain.fill(0)
            store.edit { it[key(connectionId)] = Base64.getEncoder().encodeToString(sealed) }
        }

        override suspend fun load(connectionId: Long): Credentials? {
            val encoded = store.data.first()[key(connectionId)] ?: return null
            val plain = cipher.decrypt(Base64.getDecoder().decode(encoded), ad(connectionId))
            return try {
                Credentials(json.decodeFromString(MAP_SERIALIZER, plain.decodeToString()))
            } finally {
                plain.fill(0)
            }
        }

        override fun hasCredentials(connectionId: Long): Flow<Boolean> = store.data.map { it.contains(key(connectionId)) }

        override suspend fun delete(connectionId: Long) {
            store.edit { it.remove(key(connectionId)) }
        }

        override suspend fun wipe() {
            store.edit { it.clear() }
            cipher.destroyKey()
        }

        private fun key(connectionId: Long) = stringPreferencesKey("c$connectionId")

        private fun ad(connectionId: Long) = "ollin.connection.$connectionId".encodeToByteArray()

        private companion object {
            val MAP_SERIALIZER = MapSerializer(String.serializer(), String.serializer())
        }
    }

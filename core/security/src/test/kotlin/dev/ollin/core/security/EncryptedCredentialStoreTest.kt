package dev.ollin.core.security

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.io.File
import java.security.GeneralSecurityException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tink AEAD in memory: Robolectric has no Android Keystore. Same encryption path otherwise. */
private class InMemoryCipher : SecretCipher {
    private var aead: Aead = newAead()
    var destroyed = false

    private fun newAead(): Aead {
        AeadConfig.register()
        return KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM")).getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    override fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray = aead.encrypt(plaintext, associatedData)

    override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray = aead.decrypt(ciphertext, associatedData)

    override fun destroyKey() {
        destroyed = true
        aead = newAead()
    }
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EncryptedCredentialStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private val token = "test-token-0000"
    private val cipher = InMemoryCipher()
    private lateinit var file: File

    private fun TestScope.store(): Pair<EncryptedCredentialStore, DataStore<Preferences>> {
        file = File(tmp.root, "credentials.preferences_pb")
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        return EncryptedCredentialStore(ds, cipher) to ds
    }

    @Test fun `round trip and nothing readable at rest`() =
        runTest(UnconfinedTestDispatcher()) {
            val (store, ds) = store()
            store.save(7, Credentials(mapOf("apiToken" to token, "accountId" to "acc-1")))
            assertEquals(token, store.load(7)?.get("apiToken"))
            val raw = ds.data.first()[stringPreferencesKey("c7")]!!
            assertFalse(raw.contains(token))
            assertFalse(file.readBytes().decodeToString().contains(token), "token visible in the file")
            assertTrue(store.hasCredentials(7).first())
        }

    @Test fun `a blob cannot be replayed for another connection`() =
        runTest(UnconfinedTestDispatcher()) {
            val (store, ds) = store()
            store.save(1, Credentials(mapOf("apiToken" to token)))
            val blob = ds.data.first()[stringPreferencesKey("c1")]!!
            ds.edit { it[stringPreferencesKey("c2")] = blob }
            assertFailsWith<GeneralSecurityException> { store.load(2) }
        }

    @Test fun `delete and wipe`() =
        runTest(UnconfinedTestDispatcher()) {
            val (store, _) = store()
            store.save(1, Credentials(mapOf("apiToken" to token)))
            store.save(2, Credentials(mapOf("apiToken" to token)))
            store.delete(1)
            assertNull(store.load(1))
            store.wipe()
            assertNull(store.load(2))
            assertTrue(cipher.destroyed)
        }

    @Test fun `credentials never print their values`() {
        assertFalse(Credentials(mapOf("apiToken" to token)).toString().contains(token))
    }

    @Test fun `no token-like value reaches the log`() =
        runTest(UnconfinedTestDispatcher()) {
            ShadowLog.clear()
            val (store, _) = store()
            store.save(3, Credentials(mapOf("apiToken" to token)))
            store.load(3)
            Log.i("OllinTest", "credentials ${store.load(3)}")
            val leaked = ShadowLog.getLogs().filter { it.msg?.contains(token) == true || it.msg?.contains(TOKEN_PATTERN) == true }
            assertTrue(leaked.isEmpty(), "token in log: ${leaked.map { it.tag }}")
        }

    private companion object {
        val TOKEN_PATTERN = Regex("test-token-\\d{4}|Bearer\\s+\\S+")
    }
}

package dev.ollin.core.security

import android.content.Context
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import java.security.KeyStore

/** Encrypts secrets. Production uses Tink AES256-GCM with an Android Keystore master key. */
interface SecretCipher {
    fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray

    fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray

    /** Destroys the key material. Everything encrypted with it becomes unreadable. */
    fun destroyKey()
}

internal class TinkKeystoreCipher(private val context: Context) : SecretCipher {
    @Volatile private var aead: Aead? = null

    private fun aead(): Aead =
        aead ?: synchronized(this) {
            aead ?: run {
                AeadConfig.register()
                // The keyset itself is encrypted by a non-exportable AES key in the Android Keystore.
                AndroidKeysetManager
                    .Builder()
                    .withSharedPref(context, KEYSET_NAME, KEYSET_PREFS)
                    .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
                    .withMasterKeyUri(MASTER_KEY_URI)
                    .build()
                    .keysetHandle
                    .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
                    .also { aead = it }
            }
        }

    override fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray = aead().encrypt(plaintext, associatedData)

    override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray = aead().decrypt(ciphertext, associatedData)

    override fun destroyKey() {
        synchronized(this) {
            aead = null
            context.deleteSharedPreferences(KEYSET_PREFS)
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(MASTER_KEY_ALIAS)
        }
    }

    companion object {
        // Keep in sync with app/src/main/res/xml/{backup_rules,data_extraction_rules}.xml.
        const val KEYSET_PREFS = "ollin_keyset"
        private const val KEYSET_NAME = "ollin_credentials_keyset"
        private const val MASTER_KEY_ALIAS = "ollin_master_key"
        private const val MASTER_KEY_URI = "android-keystore://$MASTER_KEY_ALIAS"
    }
}

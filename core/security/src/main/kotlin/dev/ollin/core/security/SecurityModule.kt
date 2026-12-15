package dev.ollin.core.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CredentialsDataStore

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    abstract fun credentialStore(impl: EncryptedCredentialStore): CredentialStore

    companion object {
        // File name is excluded in backup_rules.xml and data_extraction_rules.xml.
        const val CREDENTIALS_FILE = "credentials"

        @Provides
        @Singleton
        @CredentialsDataStore
        fun credentialsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(CREDENTIALS_FILE) }

        @Provides
        @Singleton
        fun cipher(
            @ApplicationContext context: Context,
        ): SecretCipher = TinkKeystoreCipher(context)
    }
}

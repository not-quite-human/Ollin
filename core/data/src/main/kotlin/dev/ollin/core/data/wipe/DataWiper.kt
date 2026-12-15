package dev.ollin.core.data.wipe

import dev.ollin.core.data.alerts.AlertLog
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.database.OllinDatabase
import dev.ollin.core.security.CredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** "Tüm verileri sil": Room, DataStore settings, encrypted credentials and the Keystore key. */
class DataWiper
    @Inject
    constructor(
        private val database: OllinDatabase,
        private val settings: SettingsRepository,
        private val credentials: CredentialStore,
        private val alertLog: AlertLog,
    ) {
        suspend fun wipeAll() =
            withContext(Dispatchers.IO) {
                credentials.wipe()
                database.clearAllTables()
                settings.clear()
                alertLog.clear()
            }
    }

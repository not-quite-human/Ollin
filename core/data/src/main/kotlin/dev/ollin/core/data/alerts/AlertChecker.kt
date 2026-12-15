package dev.ollin.core.data.alerts

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.ollin.core.data.connections.ConnectionRepository
import dev.ollin.core.data.limits.LimitsRepository
import dev.ollin.core.data.refresh.RefreshListener
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.data.usage.MetricsRepository
import dev.ollin.core.data.usage.buildUsageItems
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Shows alerts. Implemented in `:feature:alerts` (strings and notification channel live there). */
interface AlertNotifier {
    fun canNotify(): Boolean

    /** [zone] is the user's zone for any date in the text. */
    fun notify(alert: Alert, zone: ZoneId)
}

/** Remembers which alert keys were already shown; not secret, wiped with "Tüm verileri sil". */
interface AlertLog {
    suspend fun shown(): Set<String>

    suspend fun replace(keys: Set<String>)

    suspend fun clear()
}

@Singleton
class DataStoreAlertLog
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : AlertLog {
        private val store: DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(FILE) }
        private val key = stringSetPreferencesKey("shown")

        override suspend fun shown(): Set<String> = store.data.map { it[key].orEmpty() }.first()

        override suspend fun replace(keys: Set<String>) {
            store.edit { it[key] = keys }
        }

        override suspend fun clear() {
            store.edit { it.clear() }
        }

        private companion object {
            const val FILE = "alerts"
        }
    }

/**
 * After each refresh: evaluate the rules, notify only conditions that are new, and remember the
 * active set. A condition that clears is forgotten, so it can notify again next time.
 */
@Singleton
class AlertChecker
    @Inject
    constructor(
        private val connections: ConnectionRepository,
        private val limits: LimitsRepository,
        private val metrics: MetricsRepository,
        private val settings: SettingsRepository,
        private val log: AlertLog,
        private val notifier: AlertNotifier,
        private val clock: Clock,
    ) : RefreshListener {
        override suspend fun onRefreshed() {
            val now = clock.instant()
            val items = buildUsageItems(connections.connections.first(), limits.config.first(), now, metrics.values.first())
            val active = AlertRules.evaluate(items, now)
            val shown = log.shown()
            val userSettings = settings.settings.first()
            if (userSettings.alerts && notifier.canNotify()) {
                active.filter { it.key !in shown }.forEach { notifier.notify(it, userSettings.zone) }
                log.replace(active.map { it.key }.toSet())
            } else {
                // Not notifying: only forget cleared conditions, so nothing is marked shown that never was.
                log.replace(shown intersect active.map { it.key }.toSet())
            }
        }
    }

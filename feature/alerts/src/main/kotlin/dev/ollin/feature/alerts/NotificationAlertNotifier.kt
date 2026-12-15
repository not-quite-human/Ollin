package dev.ollin.feature.alerts

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.ollin.core.data.alerts.Alert
import dev.ollin.core.data.alerts.AlertKind
import dev.ollin.core.data.alerts.AlertNotifier
import dev.ollin.core.designsystem.component.categoryLabelRes
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import dev.ollin.core.designsystem.R as DesignR

/** Posts alerts. Text uses the nickname and category label only, never a service name. */
@Singleton
class NotificationAlertNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : AlertNotifier {
        private val manager = NotificationManagerCompat.from(context)

        override fun canNotify(): Boolean = manager.areNotificationsEnabled()

        // areNotificationsEnabled() is checked by the caller and covers the Android 13 permission.
        @SuppressLint("MissingPermission")
        override fun notify(alert: Alert, zone: ZoneId) {
            ensureChannel()
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(DesignR.drawable.ic_notifications)
                    .setContentTitle(alert.nickname)
                    .setContentText(text(context, alert, zone))
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text(context, alert, zone)))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(openApp())
                    .build()
            manager.notify(alert.key.hashCode(), notification)
        }

        private fun ensureChannel() {
            val channel =
                NotificationChannelCompat
                    .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(context.getString(R.string.alerts_channel_name))
                    .setDescription(context.getString(R.string.alerts_channel_description))
                    .build()
            manager.createNotificationChannel(channel)
        }

        private fun openApp(): PendingIntent? =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }

        companion object {
            const val CHANNEL_ID = "usage-alerts"

            /** The notification body; kept separate so a test can check it for service names. */
            fun text(context: Context, alert: Alert, zone: ZoneId): String {
                val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
                val category = context.getString(categoryLabelRes(alert.category))
                val metric = alert.metric?.resolve(locale).orEmpty()
                val date = alert.at?.let { DateTimeFormatter.ofPattern("d MMM HH:mm", locale).format(it.atZone(zone)) }.orEmpty()
                return when (alert.kind) {
                    AlertKind.USAGE_WARNING -> context.getString(R.string.alert_warning, category, metric, alert.percent ?: 0)
                    AlertKind.USAGE_CRITICAL -> context.getString(R.string.alert_critical, category, metric, alert.percent ?: 0)
                    AlertKind.EXPIRING -> context.getString(R.string.alert_expiring, category, metric, date)
                    AlertKind.PAUSING -> context.getString(R.string.alert_pausing, category, date)
                    AlertKind.CREDENTIALS_REJECTED -> context.getString(R.string.alert_credentials, category)
                }
            }
        }
    }

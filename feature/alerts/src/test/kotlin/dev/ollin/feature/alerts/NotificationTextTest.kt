package dev.ollin.feature.alerts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.ollin.core.data.alerts.Alert
import dev.ollin.core.data.alerts.AlertKind
import dev.ollin.core.limits.LimitsParser
import dev.ollin.core.limits.LocalizedText
import dev.ollin.core.model.Category
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34])
class NotificationTextTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val zone = ZoneId.of("Europe/Istanbul")
    private val requests = LocalizedText(tr = "Günlük istek", en = "Daily requests")

    private fun alert(kind: AlertKind) =
        Alert("1/requests/x", kind, 1, "API'm", Category.SERVERLESS, requests, percent = 86, at = Instant.parse("2026-12-17T00:00:00Z"))

    @Config(qualifiers = "tr")
    @Test
    fun turkishTextPutsThePercentSignFirstAndUsesTheUserZone() {
        assertEquals(
            "Sunucusuz fonksiyonlar · Günlük istek: %86 kullanıldı",
            NotificationAlertNotifier.text(context, alert(AlertKind.USAGE_WARNING), zone),
        )
        assertTrue("17 Ara 03:00" in NotificationAlertNotifier.text(context, alert(AlertKind.EXPIRING), zone))
    }

    @Config(qualifiers = "en")
    @Test
    fun noTextEverContainsAServiceName() {
        val names =
            LimitsParser
                .parse(File(System.getProperty("ollin.repoRoot"), "limits/limits.json").readText())
                .getOrThrow()
                .connectors
                .map { it.displayName }
        AlertKind.entries.forEach { kind ->
            val text = NotificationAlertNotifier.text(context, alert(kind), zone)
            assertTrue(names.none { text.contains(it, ignoreCase = true) }, text)
        }
    }
}

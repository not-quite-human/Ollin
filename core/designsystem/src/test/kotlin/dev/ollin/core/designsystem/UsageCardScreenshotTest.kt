package dev.ollin.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.ollin.core.designsystem.component.OllinIcons
import dev.ollin.core.designsystem.component.SectionHeader
import dev.ollin.core.designsystem.component.UsageCard
import dev.ollin.core.designsystem.component.UsageCardState
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.model.Category
import dev.ollin.core.model.UsageLevel
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Usage card: light/dark x TR/EN x font scale 1.0/2.0. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
class UsageCardScreenshotTest {
    private val tr =
        listOf(
            UsageCardState(
                "Portfolyo sitem",
                "Statik barındırma",
                OllinIcons.category(Category.STATIC_HOSTING),
                "Aylık derleme",
                0.64f,
                "320 / 500 derleme",
                "Sıfırlanma: 16 g 4 sa (1 Oca 03:00)",
                "Tahmin",
                UsageLevel.NORMAL,
                null,
                "Portfolyo sitem, statik barındırma, yüzde 64",
            ),
            UsageCardState(
                "API'm",
                "Sunucusuz fonksiyonlar",
                OllinIcons.category(Category.SERVERLESS),
                "Günlük istek",
                0.97f,
                "97.000 / 100.000 istek",
                "Sıfırlanma: 4 sa 12 dk",
                "API",
                UsageLevel.CRITICAL,
                "Limite çok yakın",
                "API'm, sunucusuz fonksiyonlar, yüzde 97",
            ),
            UsageCardState(
                "İş veritabanı",
                "Postgres veritabanı",
                OllinIcons.category(Category.POSTGRES),
                "Depolama",
                null,
                "Hizmetin API'si bu veriyi sağlamıyor",
                null,
                "Bilinmiyor",
                UsageLevel.UNKNOWN,
                null,
                "İş veritabanı, Postgres veritabanı, bilinmiyor",
            ),
        )
    private val en =
        listOf(
            tr[0].copy(
                nickname = "My portfolio",
                categoryLabel = "Static hosting",
                metricLabel = "Builds per month",
                valueText = "320 / 500 builds",
                resetText = "Resets in 16d 4h (Jan 1, 03:00)",
                sourceLabel = "Estimate",
            ),
            tr[1].copy(
                nickname = "My API",
                categoryLabel = "Serverless functions",
                metricLabel = "Requests per day",
                valueText = "97,000 / 100,000 requests",
                resetText = "Resets in 4h 12m",
                levelText = "Very close to the limit",
            ),
            tr[2].copy(
                nickname = "Work database",
                categoryLabel = "Postgres database",
                metricLabel = "Storage",
                valueText = "The service's API doesn't provide this",
                sourceLabel = "Unknown",
            ),
        )

    @Composable
    private fun Cards(cards: List<UsageCardState>, header: String) {
        Column(Modifier.padding(Spacing.screenMargin)) {
            SectionHeader(header)
            cards.forEach { UsageCard(it, Modifier.padding(bottom = Spacing.cardGap)) }
        }
    }

    @Test fun usageCards() {
        for (dark in listOf(false, true)) {
            for ((lang, cards) in listOf("tr" to tr, "en" to en)) {
                for (scale in listOf(1f, 2f)) {
                    val name = "usage_card_${if (dark) "dark" else "light"}_${lang}_${if (scale == 1f) "1x" else "2x"}"
                    captureRoboImage("src/test/snapshots/$name.png") {
                        val density = LocalDensity.current
                        CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                            OllinTheme(darkTheme = dark) {
                                Surface { Cards(if (scale == 1f) cards else cards.take(1), if (lang == "tr") "Kullanım" else "Usage") }
                            }
                        }
                    }
                }
            }
        }
    }
}

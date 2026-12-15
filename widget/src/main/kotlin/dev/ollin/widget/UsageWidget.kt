package dev.ollin.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.ollin.core.designsystem.component.categoryLabelRes
import dev.ollin.core.designsystem.theme.OllinSchemes
import dev.ollin.core.limits.Countdown
import dev.ollin.core.limits.minutesUntil
import dev.ollin.core.model.UsageLevel
import java.util.Locale
import androidx.glance.color.ColorProvider as dayNightColor

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun loader(): WidgetSnapshotLoader
}

/** Home-screen widget: the connections closest to their limits. Updated after every refresh. */
class UsageWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locale = context.resources.configuration.locales[0] ?: Locale.ENGLISH
        val snapshot = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java).loader().load(locale)
        provideContent {
            // Below API 31 there are no system dynamic colors: use the app's graphite palette.
            val colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceTheme.colors else fallbackColors
            GlanceTheme(colors = colors) { Content(snapshot) }
        }
    }

    companion object {
        val SMALL = DpSize(110.dp, 40.dp)
        val MEDIUM = DpSize(180.dp, 110.dp)
        val LARGE = DpSize(250.dp, 200.dp)
        private val fallbackColors = ColorProviders(light = OllinSchemes.light, dark = OllinSchemes.dark)
    }
}

class UsageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UsageWidget()
}

@Composable
private fun Content(snapshot: WidgetSnapshot) {
    val context = LocalContext.current
    val size = LocalSize.current
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
    val background =
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(amoledBackground(context, GlanceTheme.colors.widgetBackground))
    // Rounded corners are drawn by Glance on API 31+ only, where the system radius exists.
    val rounded =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            background.cornerRadius(android.R.dimen.system_app_widget_background_radius)
        } else {
            background
        }
    val base = rounded.padding(12.dp)
    val modifier = if (launch != null) base.clickable(actionStartActivity(launch)) else base
    val maxRows =
        when {
            size.height < UsageWidget.MEDIUM.height -> 1
            size.height < UsageWidget.LARGE.height -> 2
            else -> WidgetSnapshotLoader.MAX_ROWS
        }
    Column(modifier) {
        when {
            !snapshot.hasConnections -> {
                Note(context.getString(R.string.widget_empty))
            }

            else -> {
                snapshot.rows.take(maxRows).forEach { row ->
                    RowLine(row, snapshot, compact = maxRows == 1)
                    Spacer(GlanceModifier.height(6.dp))
                }
                if (snapshot.hasError && maxRows > 1) Note(context.getString(R.string.widget_refresh_failed), error = true)
            }
        }
    }
}

@Composable
private fun RowLine(row: WidgetRow, snapshot: WidgetSnapshot, compact: Boolean) {
    val context = LocalContext.current
    val locale = snapshot.locale
    val trailing =
        row.percent?.let { context.getString(R.string.widget_percent, it) }
            ?: row.nextReset?.let { Countdown.format(minutesUntil(snapshot.now, it), locale) }
            ?: ""
    val trailingColor: ColorProvider =
        when (row.level) {
            UsageLevel.CRITICAL -> GlanceTheme.colors.error
            UsageLevel.WARNING -> GlanceTheme.colors.tertiary
            else -> GlanceTheme.colors.onSurface
        }
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.defaultWeight()) {
            Text(
                row.nickname,
                maxLines = 1,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            )
            if (!compact) {
                Text(
                    context.getString(categoryLabelRes(row.category)) + " · " + row.metric.resolve(locale),
                    maxLines = 1,
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                )
            }
        }
        Text(trailing, style = TextStyle(color = trailingColor, fontSize = 14.sp, fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun Note(text: String, error: Boolean = false) {
    Text(
        text,
        style = TextStyle(color = if (error) GlanceTheme.colors.error else GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
    )
}

/**
 * The theme's widget background by day and pure black at night, so the widget sits flush on
 * AMOLED home screens. The day color is resolved once per render, like the rest of the content.
 */
private fun amoledBackground(context: Context, themed: ColorProvider): ColorProvider {
    val dayConfig =
        Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
        }
    val day = themed.getColor(context.createConfigurationContext(dayConfig))
    return dayNightColor(day = day, night = Color.Black)
}

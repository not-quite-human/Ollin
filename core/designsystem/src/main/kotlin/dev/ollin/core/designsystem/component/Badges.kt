package dev.ollin.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.model.UsageLevel

/** Where a value comes from: "API", "Tahmin / Estimate", "Bilinmiyor / Unknown", "Elle / Manual". */
@Composable
fun SourceBadge(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xxs),
        )
    }
}

/** Warning / critical state: always icon + text, never color alone. */
@Composable
fun LevelLabel(level: UsageLevel, text: String, modifier: Modifier = Modifier) {
    val (icon, color) =
        when (level) {
            UsageLevel.CRITICAL -> OllinIcons.Error to MaterialTheme.colorScheme.error
            UsageLevel.WARNING -> OllinIcons.Warning to OllinTheme.status.warning
            else -> return
        }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

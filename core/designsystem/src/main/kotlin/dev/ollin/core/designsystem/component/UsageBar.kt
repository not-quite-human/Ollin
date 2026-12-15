package dev.ollin.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.model.UsageLevel

/** Determinate usage bar; the indicator exposes progressBarRangeInfo to accessibility services. */
@Composable
fun UsageBar(progress: Float, level: UsageLevel, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth(),
        color = levelColor(level),
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
fun levelColor(level: UsageLevel): Color =
    when (level) {
        UsageLevel.CRITICAL -> MaterialTheme.colorScheme.error
        UsageLevel.WARNING -> OllinTheme.status.warning
        UsageLevel.NORMAL, UsageLevel.UNKNOWN -> MaterialTheme.colorScheme.primary
    }

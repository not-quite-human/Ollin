package dev.ollin.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ollin.core.designsystem.theme.Spacing
import dev.ollin.core.designsystem.theme.tabular
import dev.ollin.core.model.UsageLevel

/** Everything a usage card shows, already localized by the caller. */
data class UsageCardState(
    val nickname: String,
    val categoryLabel: String,
    val categoryIcon: Int,
    val metricLabel: String,
    /** 0..1, or null when the value is unknown. */
    val progress: Float?,
    val valueText: String,
    val resetText: String?,
    val sourceLabel: String,
    val level: UsageLevel,
    val levelText: String?,
    /** One spoken unit, e.g. "Portfolyo sitem, statik barındırma, yüzde 64, sıfırlanmaya 16 gün". */
    val spokenSummary: String,
    /** Last refresh failed: an actionable message, shown with the error icon and color. */
    val errorText: String? = null,
)

/** Usage card anatomy from the design rules: nickname, category, bar, value, reset, source badge. */
@Composable
fun UsageCard(
    state: UsageCardState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(Spacing.l)
                    .clearAndSetSemantics {
                        contentDescription = state.spokenSummary
                        stateDescription = state.valueText
                        state.progress?.let { progressBarRangeInfo = ProgressBarRangeInfo(it.coerceIn(0f, 1f), 0f..1f) }
                    },
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Icon(
                        painterResource(state.categoryIcon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(state.nickname, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            state.categoryLabel + " · " + state.metricLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                state.progress?.let { UsageBar(it, state.level) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(state.valueText, style = MaterialTheme.typography.bodyMedium.tabular(), modifier = Modifier.weight(1f))
                    SourceBadge(state.sourceLabel)
                }
                state.resetText?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.levelText != null) LevelLabel(state.level, state.levelText)
                state.errorText?.let { LevelLabel(UsageLevel.CRITICAL, it) }
            }
            trailing?.invoke()
        }
    }
    if (onClick != null) {
        OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) { content() }
    } else {
        OutlinedCard(modifier = modifier.fillMaxWidth()) { content() }
    }
}

/** Section title, announced as a heading. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            modifier
                .padding(vertical = Spacing.s)
                .semantics { heading() },
    )
}

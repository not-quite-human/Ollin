package dev.ollin.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.ollin.core.data.usage.UsageItem
import dev.ollin.core.designsystem.component.OllinIcons
import dev.ollin.core.designsystem.component.UsageCardState
import dev.ollin.core.designsystem.component.amountWithUnit
import dev.ollin.core.designsystem.component.categoryLabel
import dev.ollin.core.designsystem.component.currentLocale
import dev.ollin.core.designsystem.component.formatNumber
import dev.ollin.core.designsystem.component.localized
import dev.ollin.core.designsystem.component.sourceLabel
import dev.ollin.core.limits.Countdown
import dev.ollin.core.limits.ResetRule
import dev.ollin.core.limits.minutesUntil
import dev.ollin.core.model.MetricSource
import dev.ollin.core.model.UsageLevel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import dev.ollin.core.designsystem.R as DesignR

/** Turns a dashboard item into card text. Only nickname + category label; never a service name. */
@Composable
internal fun usageCardState(item: UsageItem, zone: ZoneId, now: Instant, showError: Boolean = true): UsageCardState {
    val locale = currentLocale()
    val category = categoryLabel(item.connector.category)
    val limit = item.limit.limit
    val reset = item.nextReset
    val expired = item.limit.reset is ResetRule.ExpiresAt && reset != null && !reset.isAfter(now)

    val value = item.value
    // Categories without an API credential (limit + countdown only) never show a refresh error.
    val error =
        item.connection.lastError
            ?.takeIf { showError && item.connector.credential != null }
            ?.let { errorText(it) }
    val limitText = limit?.let { amountWithUnit(it, item.limit.unit) }
    val valueText =
        when {
            value != null && limitText != null -> {
                stringResource(R.string.dashboard_value_of_limit, formatNumber(value, locale), limitText)
            }

            value != null -> {
                amountWithUnit(value, item.limit.unit)
            }

            limitText == null -> {
                stringResource(R.string.dashboard_varies)
            }

            item.source == MetricSource.UNKNOWN -> {
                stringResource(R.string.dashboard_limit_only, limitText) + " · " + stringResource(R.string.dashboard_not_available)
            }

            else -> {
                stringResource(R.string.dashboard_not_refreshed, limitText)
            }
        }

    val resetText =
        item.nextReset?.let { reset ->
            val at = DateTimeFormatter.ofPattern("d MMM HH:mm", locale).format(reset.atZone(zone))
            val left = Countdown.format(minutesUntil(now, reset), locale)
            when {
                expired -> stringResource(R.string.dashboard_expired, at)
                item.limit.reset is ResetRule.ExpiresAt -> stringResource(R.string.dashboard_expires_in, left, at)
                item.limit.reset is ResetRule.Rolling -> stringResource(R.string.dashboard_pauses_in, left, at)
                else -> stringResource(R.string.dashboard_resets_in, left, at)
            }
        }

    val level = if (expired) UsageLevel.CRITICAL else item.level
    val levelText =
        when (level) {
            UsageLevel.WARNING -> stringResource(DesignR.string.level_warning)
            UsageLevel.CRITICAL -> stringResource(DesignR.string.level_critical)
            else -> null
        }
    val percentText = item.percent?.let { stringResource(R.string.dashboard_spoken_percent, it.roundToInt()) } ?: sourceLabel(item.source)
    val metric = localized(item.limit.label).let { label -> item.resourceLabel?.let { "$label · $it" } ?: label }
    return UsageCardState(
        nickname = item.connection.nickname,
        categoryLabel = category,
        categoryIcon = OllinIcons.category(item.connector.category),
        metricLabel = metric,
        progress = item.percent?.let { (it / 100.0).toFloat() },
        valueText = valueText,
        resetText = resetText,
        sourceLabel = sourceLabel(item.source),
        level = level,
        levelText = levelText,
        errorText = error,
        spokenSummary =
            stringResource(
                R.string.dashboard_spoken,
                item.connection.nickname,
                category,
                metric,
                listOfNotNull(percentText, resetText, error).joinToString(", "),
            ),
    )
}

/** Maps a stored refresh error code to an actionable message. Codes come from ConnectorError. */
@Composable
private fun errorText(code: String): String =
    stringResource(
        when (code) {
            "auth" -> R.string.dashboard_error_auth
            "rate-limited" -> R.string.dashboard_error_rate_limited
            "network" -> R.string.dashboard_error_network
            "service-down" -> R.string.dashboard_error_service_down
            "not-found" -> R.string.dashboard_error_not_found
            "no-credentials" -> R.string.dashboard_error_no_credentials
            else -> R.string.dashboard_error_other
        },
    )

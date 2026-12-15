package dev.ollin.core.data.alerts

import dev.ollin.core.data.usage.UsageItem
import dev.ollin.core.limits.LocalizedText
import dev.ollin.core.limits.ResetRule
import dev.ollin.core.model.Category
import dev.ollin.core.model.UsageLevel
import java.time.Duration
import java.time.Instant

enum class AlertKind { USAGE_WARNING, USAGE_CRITICAL, EXPIRING, PAUSING, CREDENTIALS_REJECTED }

/**
 * One condition that should notify once. [key] is stable while the condition holds, so the
 * same alert is not repeated; once the condition clears and returns, it notifies again.
 */
data class Alert(
    val key: String,
    val kind: AlertKind,
    val connectionId: Long,
    val nickname: String,
    val category: Category,
    val metric: LocalizedText?,
    val percent: Int? = null,
    val at: Instant? = null,
)

object AlertRules {
    val EXPIRY_WINDOW: Duration = Duration.ofDays(3)
    val PAUSE_WINDOW: Duration = Duration.ofDays(2)

    fun evaluate(items: List<UsageItem>, now: Instant): List<Alert> {
        val usage =
            items.mapNotNull { item ->
                val base = "${item.connection.id}/${item.limit.key}"
                val label = item.limit.label
                val reset = item.nextReset
                when {
                    item.limit.reset is ResetRule.ExpiresAt && reset != null && Duration.between(now, reset) <= EXPIRY_WINDOW -> {
                        alert(item, "$base/expiring", AlertKind.EXPIRING, label, at = reset)
                    }

                    item.limit.reset is ResetRule.Rolling && reset != null && Duration.between(now, reset) <= PAUSE_WINDOW -> {
                        alert(item, "$base/pausing", AlertKind.PAUSING, label, at = reset)
                    }

                    item.level == UsageLevel.CRITICAL -> {
                        alert(item, "$base/critical", AlertKind.USAGE_CRITICAL, label, percent = item.percent?.toInt())
                    }

                    item.level == UsageLevel.WARNING -> {
                        alert(item, "$base/warning", AlertKind.USAGE_WARNING, label, percent = item.percent?.toInt())
                    }

                    else -> {
                        null
                    }
                }
            }
        val rejected =
            items
                .distinctBy { it.connection.id }
                .filter { it.connection.lastError == AUTH_ERROR && it.connector.credential != null }
                .map { alert(it, "${it.connection.id}/credentials", AlertKind.CREDENTIALS_REJECTED, metric = null) }
        return usage + rejected
    }

    private fun alert(
        item: UsageItem,
        key: String,
        kind: AlertKind,
        metric: LocalizedText?,
        percent: Int? = null,
        at: Instant? = null,
    ) = Alert(key, kind, item.connection.id, item.connection.nickname, item.connector.category, metric, percent, at)

    private const val AUTH_ERROR = "auth"
}

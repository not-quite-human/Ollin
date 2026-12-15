package dev.ollin.core.designsystem.component

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.ollin.core.designsystem.R
import dev.ollin.core.limits.LimitUnit
import dev.ollin.core.limits.LocalizedText
import dev.ollin.core.model.Category
import dev.ollin.core.model.MetricSource
import java.text.NumberFormat
import java.util.Locale

/** User-visible category label. Never a service name. */
@StringRes
fun categoryLabelRes(category: Category): Int =
    when (category) {
        Category.STATIC_HOSTING -> R.string.category_static_hosting
        Category.SERVERLESS -> R.string.category_serverless
        Category.WEB_SERVICE -> R.string.category_web_service
        Category.POSTGRES -> R.string.category_postgres
        Category.AI_API -> R.string.category_ai_api
        Category.GPU_NOTEBOOK -> R.string.category_gpu_notebook
        Category.DYNAMIC_DNS -> R.string.category_dynamic_dns
        Category.CLOUD_CREDITS -> R.string.category_cloud_credits
    }

@StringRes
fun sourceLabelRes(source: MetricSource): Int =
    when (source) {
        MetricSource.API -> R.string.source_api
        MetricSource.LOCAL_ESTIMATE -> R.string.source_estimate
        MetricSource.MANUAL -> R.string.source_manual
        MetricSource.UNKNOWN -> R.string.source_unknown
    }

@PluralsRes
fun unitRes(unit: LimitUnit): Int =
    when (unit) {
        LimitUnit.BUILD -> R.plurals.unit_build
        LimitUnit.REQUEST -> R.plurals.unit_request
        LimitUnit.NEURON -> R.plurals.unit_neuron
        LimitUnit.HOUR -> R.plurals.unit_hour
        LimitUnit.CU_HOUR -> R.plurals.unit_cu_hour
        LimitUnit.PROJECT -> R.plurals.unit_project
        LimitUnit.GIGABYTE -> R.plurals.unit_gigabyte
        LimitUnit.MEGABYTE -> R.plurals.unit_megabyte
        LimitUnit.DAY -> R.plurals.unit_day
        LimitUnit.COUNT -> R.plurals.unit_count
    }

@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun categoryLabel(category: Category): String = stringResource(categoryLabelRes(category))

@Composable
fun sourceLabel(source: MetricSource): String = stringResource(sourceLabelRes(source))

@Composable
fun localized(text: LocalizedText): String = text.resolve(currentLocale())

/** "500 builds" / "500 derleme", grouped for the locale. */
@Composable
fun amountWithUnit(amount: Double, unit: LimitUnit): String {
    val number = formatNumber(amount, currentLocale())
    val quantity = if (amount == 1.0) 1 else 2
    return number + " " + pluralStringResource(unitRes(unit), quantity)
}

fun formatNumber(amount: Double, locale: Locale): String =
    NumberFormat
        .getNumberInstance(locale)
        .apply {
            maximumFractionDigits = if (amount >= 100) 0 else 1
        }.format(amount)

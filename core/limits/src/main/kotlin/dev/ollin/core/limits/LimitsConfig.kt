package dev.ollin.core.limits

import dev.ollin.core.model.Category
import dev.ollin.core.model.ConnectorId
import dev.ollin.core.model.MetricSource
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.Locale

/** Parsed `limits/limits.json`. Field names are a contract with `.github/scripts/data_check.py`. */
@Serializable
data class LimitsConfig(
    val version: Int,
    val generatedAt: String,
    val connectors: List<ConnectorConfig>,
) {
    fun connector(id: ConnectorId): ConnectorConfig? = connectors.firstOrNull { it.id == id.value }
}

@Serializable
data class ConnectorConfig(
    val id: String,
    val category: Category,
    /** Plain-text service name. Only for connect, setup and credential screens. */
    val displayName: String,
    val requiresCard: Boolean,
    val urls: ConnectorUrls,
    val credential: CredentialSpec?,
    val setup: List<SetupStep>,
    val limits: List<LimitSpec>,
    val verifiedOn: String,
    val sourceUrls: List<String>,
) {
    val connectorId: ConnectorId get() = ConnectorId(id)
    val verifiedOnDate: LocalDate get() = LocalDate.parse(verifiedOn)
}

@Serializable
data class ConnectorUrls(
    val signUp: String,
    val dashboard: String,
    val docs: String,
    val usage: String? = null,
)

@Serializable
data class LocalizedText(val tr: String, val en: String) {
    fun resolve(locale: Locale): String = if (locale.language == "tr") tr else en
}

@Serializable
data class CredentialSpec(
    val fields: List<CredentialField>,
    val scopes: List<String>,
    val createTokenUrl: String,
)

@Serializable
data class CredentialField(
    val key: String,
    val label: LocalizedText,
    val secret: Boolean,
    val hint: LocalizedText? = null,
)

@Serializable
data class SetupStep(
    val id: String,
    val title: LocalizedText,
    val body: LocalizedText,
    val link: String? = null,
)

@Serializable
data class LimitSpec(
    val key: String,
    val label: LocalizedText,
    /** null when the service states no single number (e.g. limits vary per model). */
    val limit: Double?,
    val unit: LimitUnit,
    val scope: LimitScope = LimitScope.ACCOUNT,
    val reset: ResetRule,
    val source: MetricSource,
)

@Serializable
enum class LimitUnit {
    @SerialName("build")
    BUILD,

    @SerialName("request")
    REQUEST,

    @SerialName("neuron")
    NEURON,

    @SerialName("hour")
    HOUR,

    @SerialName("cu-hour")
    CU_HOUR,

    @SerialName("project")
    PROJECT,

    @SerialName("gigabyte")
    GIGABYTE,

    @SerialName("megabyte")
    MEGABYTE,

    @SerialName("day")
    DAY,

    @SerialName("count")
    COUNT,
}

@Serializable
enum class LimitScope {
    @SerialName("account")
    ACCOUNT,

    @SerialName("project")
    PROJECT,

    @SerialName("workspace")
    WORKSPACE,

    @SerialName("resource")
    RESOURCE,
}

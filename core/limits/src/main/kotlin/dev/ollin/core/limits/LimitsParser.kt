package dev.ollin.core.limits

import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Parses and checks a limits file. Used for the bundled asset and for remote updates; a remote
 * file is only accepted when this succeeds and its version is higher than the one in use.
 */
object LimitsParser {
    private val json =
        Json {
            ignoreUnknownKeys = true
            classDiscriminator = "type"
        }

    fun parse(text: String): Result<LimitsConfig> =
        runCatching {
            json.decodeFromString(LimitsConfig.serializer(), text).also(::check)
        }

    private fun check(config: LimitsConfig) {
        require(config.version >= 1) { "version must be >= 1" }
        LocalDate.parse(config.generatedAt)
        require(config.connectors.isNotEmpty()) { "no connectors" }
        val ids = config.connectors.map { it.id }
        require(ids.size == ids.toSet().size) { "duplicate connector ids: ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}" }
        config.connectors.forEach { connector ->
            connector.connectorId
            connector.verifiedOnDate
            require(connector.displayName.isNotBlank()) { "${connector.id}: blank displayName" }
            require(connector.sourceUrls.isNotEmpty()) { "${connector.id}: no sourceUrls" }
            val urls =
                connector.sourceUrls +
                    listOfNotNull(
                        connector.urls.signUp,
                        connector.urls.dashboard,
                        connector.urls.docs,
                        connector.urls.usage,
                        connector.credential?.createTokenUrl,
                    ) + connector.setup.mapNotNull { it.link }
            urls.forEach { require(it.startsWith("https://")) { "${connector.id}: not https: $it" } }
            require(connector.setup.isNotEmpty()) { "${connector.id}: empty setup guide" }
            val keys = connector.limits.map { it.key }
            require(keys.size == keys.toSet().size) { "${connector.id}: duplicate limit keys" }
        }
    }

    /** True when [candidate] may replace [current]: apps never accept an equal or lower version. */
    fun isNewer(candidate: LimitsConfig, current: LimitsConfig?): Boolean = current == null || candidate.version > current.version
}

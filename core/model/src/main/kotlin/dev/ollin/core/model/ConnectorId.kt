package dev.ollin.core.model

/** Stable internal connector id, e.g. `serverless.cf-workers`. Never shown to users. */
@JvmInline
value class ConnectorId(val value: String) {
    init {
        require(PATTERN.matches(value)) { "Invalid connector id: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("^[a-z][a-z-]*\\.[a-z][a-z0-9-]*$")
    }
}

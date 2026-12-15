package dev.ollin.core.model

/** Where a usage value comes from. Anything other than [API] is always labelled in the UI. */
enum class MetricSource {
    API,
    LOCAL_ESTIMATE,
    MANUAL,
    UNKNOWN,
}

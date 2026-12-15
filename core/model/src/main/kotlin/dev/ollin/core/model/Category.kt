package dev.ollin.core.model

/** User-visible grouping. Labels come from string resources, never from service names. */
enum class Category {
    STATIC_HOSTING,
    SERVERLESS,
    WEB_SERVICE,
    POSTGRES,
    AI_API,
    GPU_NOTEBOOK,
    DYNAMIC_DNS,
    CLOUD_CREDITS,
}

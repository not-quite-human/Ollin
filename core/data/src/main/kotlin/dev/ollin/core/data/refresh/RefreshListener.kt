package dev.ollin.core.data.refresh

/** Runs after every refresh pass (alerts, widget). Bound into a Hilt `Set<RefreshListener>`. */
interface RefreshListener {
    suspend fun onRefreshed()
}

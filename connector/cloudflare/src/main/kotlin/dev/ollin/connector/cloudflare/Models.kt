package dev.ollin.connector.cloudflare

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class Envelope<T>(
    val success: Boolean = false,
    val result: T? = null,
    val errors: List<ApiMessage> = emptyList(),
    @SerialName("result_info") val resultInfo: ResultInfo? = null,
)

@Serializable
internal data class ApiMessage(val code: Int = 0)

@Serializable
internal data class ResultInfo(
    val page: Int? = null,
    @SerialName("total_pages") val totalPages: Int? = null,
)

@Serializable
internal data class PagesProject(
    val name: String,
    /** Most recent production deployment. */
    @SerialName("canonical_deployment") val canonicalDeployment: Deployment? = null,
)

@Serializable
internal data class Deployment(
    val id: String,
    @SerialName("created_on") val createdOn: String? = null,
)

@Serializable
internal data class GraphQlRequest(val query: String, val variables: RequestsVariables)

@Serializable
internal data class RequestsVariables(val accountTag: String, val start: String, val end: String)

@Serializable
internal data class GraphQlResponse(val data: GraphQlData? = null, val errors: List<GraphQlError>? = null)

@Serializable
internal data class GraphQlError(val message: String = "")

@Serializable
internal data class GraphQlData(val viewer: Viewer? = null)

@Serializable
internal data class Viewer(val accounts: List<AccountData> = emptyList())

@Serializable
internal data class AccountData(val workersInvocationsAdaptive: List<InvocationGroup> = emptyList())

@Serializable
internal data class InvocationGroup(val sum: InvocationSum)

@Serializable
internal data class InvocationSum(val requests: Double = 0.0)

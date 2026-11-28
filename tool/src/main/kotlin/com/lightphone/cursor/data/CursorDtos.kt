package com.lightphone.cursor.data

import com.lightphone.cursor.model.AgentDetail
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.model.AgentStatus
import com.lightphone.cursor.model.AgentSummary
import com.lightphone.cursor.model.CreatedAgent
import com.lightphone.cursor.model.GitBranch
import com.lightphone.cursor.model.Me
import com.lightphone.cursor.model.RepoRef
import com.lightphone.cursor.model.RunDetail
import com.lightphone.cursor.model.RunId
import com.lightphone.cursor.model.RunStatus
import com.lightphone.cursor.model.RunSummary
import kotlinx.serialization.Serializable

@Serializable
internal data class MeDto(
    val apiKeyName: String? = null,
    val userEmail: String? = null,
    val userFirstName: String? = null,
    val userLastName: String? = null,
) {
    fun toMe(): Me {
        val name = listOfNotNull(userFirstName, userLastName)
            .joinToString(" ")
            .ifBlank { null }
        return Me(
            apiKeyName = apiKeyName ?: "API key",
            userEmail = userEmail,
            userDisplayName = name,
        )
    }
}

@Serializable
internal data class AgentListDto(val items: List<AgentDto> = emptyList())

@Serializable
internal data class AgentDto(
    val id: String,
    val name: String? = null,
    val status: String? = null,
    val url: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val latestRunId: String? = null,
    val repos: List<RepoDto>? = null,
    val autoCreatePR: Boolean? = null,
) {
    fun toSummary(): AgentSummary = AgentSummary(
        id = AgentId(id),
        name = name?.ifBlank { null } ?: id,
        status = parseAgentStatus(status),
        url = url,
        createdAt = createdAt,
        updatedAt = updatedAt,
        latestRunId = latestRunId?.let(::RunId),
    )

    fun toDetail(): AgentDetail = AgentDetail(
        summary = toSummary(),
        repos = repos.orEmpty().map { it.toRepo() },
        autoCreatePr = autoCreatePR,
    )
}

@Serializable
internal data class RepoDto(
    val url: String,
    val startingRef: String? = null,
) {
    fun toRepo(): RepoRef = RepoRef(url = url, startingRef = startingRef)
}

@Serializable
internal data class RepoListDto(val items: List<RepoDto> = emptyList())

@Serializable
internal data class RunListDto(val items: List<RunDto> = emptyList())

@Serializable
internal data class RunDto(
    val id: String,
    val agentId: String? = null,
    val status: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val durationMs: Long? = null,
    val result: String? = null,
    val git: GitDto? = null,
) {
    fun toSummary(fallbackAgentId: String? = null): RunSummary = RunSummary(
        id = RunId(id),
        agentId = AgentId(agentId ?: fallbackAgentId ?: ""),
        status = parseRunStatus(status),
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    fun toDetail(fallbackAgentId: String? = null): RunDetail = RunDetail(
        summary = toSummary(fallbackAgentId),
        durationMs = durationMs,
        result = result,
        branches = git?.branches.orEmpty().map { it.toBranch() },
    )
}

@Serializable
internal data class GitDto(val branches: List<GitBranchDto> = emptyList())

@Serializable
internal data class GitBranchDto(
    val repoUrl: String,
    val branch: String? = null,
    val prUrl: String? = null,
) {
    fun toBranch(): GitBranch = GitBranch(repoUrl = repoUrl, branch = branch, prUrl = prUrl)
}

@Serializable
internal data class CreateAgentResponseDto(
    val agent: AgentDto,
    val run: RunDto? = null,
) {
    fun toCreated(): CreatedAgent = CreatedAgent(
        agent = agent.toSummary(),
        run = run?.toSummary(agent.id) ?: RunSummary(
            id = RunId(""),
            agentId = AgentId(agent.id),
            status = RunStatus.UNKNOWN,
            createdAt = null,
            updatedAt = null,
        ),
    )
}

@Serializable
internal data class FollowUpResponseDto(val run: RunDto)

@Serializable
internal data class ApiErrorBody(val error: ApiErrorDetail? = null)

@Serializable
internal data class ApiErrorDetail(
    val code: String? = null,
    val message: String? = null,
)

@Serializable
internal data class CreateAgentBody(
    val prompt: PromptBody,
    val name: String? = null,
    val repos: List<RepoBody>? = null,
    val autoCreatePR: Boolean? = null,
)

@Serializable
internal data class FollowUpBody(val prompt: PromptBody)

@Serializable
internal data class PromptBody(val text: String)

@Serializable
internal data class RepoBody(
    val url: String,
    val startingRef: String? = null,
)

internal fun parseAgentStatus(raw: String?): AgentStatus = when (raw?.uppercase()) {
    "ACTIVE" -> AgentStatus.ACTIVE
    "IDLE" -> AgentStatus.IDLE
    "ARCHIVED" -> AgentStatus.ARCHIVED
    else -> AgentStatus.UNKNOWN
}

internal fun parseRunStatus(raw: String?): RunStatus = when (raw?.uppercase()) {
    "CREATING" -> RunStatus.CREATING
    "RUNNING" -> RunStatus.RUNNING
    "WAITING_FOR_BACKGROUND_WORK" -> RunStatus.WAITING_FOR_BACKGROUND_WORK
    "FINISHED" -> RunStatus.FINISHED
    "ERROR" -> RunStatus.ERROR
    "CANCELLED" -> RunStatus.CANCELLED
    "EXPIRED" -> RunStatus.EXPIRED
    else -> RunStatus.UNKNOWN
}

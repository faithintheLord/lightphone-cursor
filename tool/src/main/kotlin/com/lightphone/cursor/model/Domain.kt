package com.lightphone.cursor.model

@JvmInline
value class ApiKey(val value: String)

@JvmInline
value class AgentId(val value: String)

@JvmInline
value class RunId(val value: String)

data class Pairing(val apiKey: ApiKey)

data class Me(
    val apiKeyName: String,
    val userEmail: String?,
    val userDisplayName: String?,
)

enum class AgentStatus {
    ACTIVE,
    IDLE,
    ARCHIVED,
    UNKNOWN,
}

enum class RunStatus {
    CREATING,
    RUNNING,
    WAITING_FOR_BACKGROUND_WORK,
    FINISHED,
    ERROR,
    CANCELLED,
    EXPIRED,
    UNKNOWN,
}

data class AgentSummary(
    val id: AgentId,
    val name: String,
    val status: AgentStatus,
    val url: String?,
    val createdAt: String?,
    val updatedAt: String?,
    val latestRunId: RunId?,
)

data class RepoRef(
    val url: String,
    val startingRef: String? = null,
)

data class GitBranch(
    val repoUrl: String,
    val branch: String?,
    val prUrl: String?,
)

data class AgentDetail(
    val summary: AgentSummary,
    val repos: List<RepoRef>,
    val autoCreatePr: Boolean?,
)

data class RunSummary(
    val id: RunId,
    val agentId: AgentId,
    val status: RunStatus,
    val createdAt: String?,
    val updatedAt: String?,
)

data class RunDetail(
    val summary: RunSummary,
    val durationMs: Long?,
    val result: String?,
    val branches: List<GitBranch>,
)

data class CreateAgentRequest(
    val prompt: String,
    val repoUrl: String? = null,
    val name: String? = null,
    val autoCreatePr: Boolean = true,
)

data class CreatedAgent(
    val agent: AgentSummary,
    val run: RunSummary?,
)

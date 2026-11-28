package com.lightphone.cursor.ui.agent

import androidx.lifecycle.viewModelScope
import com.lightphone.cursor.CursorApp
import com.lightphone.cursor.model.AgentDetail
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.model.AgentStatus
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.RunDetail
import com.lightphone.cursor.ui.CursorMessages
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import com.thelightphone.sdk.SimpleLightScreen
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AgentUiState(
    val loading: Boolean = true,
    val agent: AgentDetail? = null,
    val latestRun: RunDetail? = null,
    val runs: List<RunDetail> = emptyList(),
    val errorMessage: String? = null,
) {
    val canReply: Boolean
        get() = agent?.summary?.status == AgentStatus.IDLE
}

class AgentViewModel(
    lightContext: SealedLightContext,
    private val agentId: AgentId,
) : LightViewModel<Unit>() {
    private val app = CursorApp.ensureInitialized(lightContext)
    private val _state = MutableStateFlow(AgentUiState())
    val state: StateFlow<AgentUiState> = _state.asStateFlow()
    private var pollJob: Job? = null
    private var refreshJob: Job? = null

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        refresh(startPolling = true)
    }

    fun refresh(startPolling: Boolean = true) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, errorMessage = null)
            try {
                val detail = app.api.getAgent(agentId)
                val runs = loadRuns()
                val latest = detail.summary.latestRunId?.let { id ->
                    runs.firstOrNull { it.summary.id == id }
                        ?: runCatching { app.api.getRun(agentId, id) }.getOrNull()
                } ?: runs.firstOrNull()
                _state.value = AgentUiState(
                    loading = false,
                    agent = detail,
                    latestRun = latest,
                    runs = runs,
                )
                if (startPolling) maybePoll(detail.summary.status)
            } catch (e: CancellationException) {
                throw e
            } catch (e: CursorError) {
                _state.value = _state.value.copy(loading = false, errorMessage = CursorMessages.error(e))
            }
        }
    }

    private suspend fun loadRuns(): List<RunDetail> {
        val runSummaries = app.api.listRuns(agentId, limit = 10)
        return runSummaries.map { summary ->
            runCatching { app.api.getRun(agentId, summary.id) }
                .getOrElse {
                    RunDetail(
                        summary = summary,
                        durationMs = null,
                        result = null,
                        branches = emptyList(),
                    )
                }
        }
    }

    private fun maybePoll(status: AgentStatus) {
        pollJob?.cancel()
        if (status != AgentStatus.ACTIVE) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(5_000)
                try {
                    val detail = app.api.getAgent(agentId)
                    val runs = loadRuns()
                    val latestId = detail.summary.latestRunId
                    val latest = latestId?.let { id ->
                        runs.firstOrNull { it.summary.id == id }
                            ?: runCatching { app.api.getRun(agentId, id) }.getOrNull()
                    } ?: runs.firstOrNull()
                    _state.value = _state.value.copy(
                        agent = detail,
                        latestRun = latest,
                        runs = runs,
                        loading = false,
                    )
                    if (detail.summary.status != AgentStatus.ACTIVE) {
                        refresh(startPolling = false)
                        break
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: CursorError) {
                    // Keep polling; next tick may recover.
                }
            }
        }
    }

    override fun onCleared() {
        pollJob?.cancel()
        refreshJob?.cancel()
        super.onCleared()
    }
}

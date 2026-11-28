package com.lightphone.cursor.ui

import com.lightphone.cursor.model.AgentStatus
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.RunStatus

object CursorMessages {
    const val PAIR_PAGE_URL = "faithinthelord.github.io/lightphone-cursor/pair"

    fun error(error: CursorError): String = when (error) {
        CursorError.NotPaired -> "Pair with a Cursor API key first."
        CursorError.Unauthorized -> "API key rejected. Pair again."
        CursorError.Forbidden -> "This key cannot use Cloud Agents."
        CursorError.AgentBusy -> "Agent is still working. Wait or refresh."
        is CursorError.RateLimited ->
            "Rate limited" + (error.retryAfterSeconds?.let { ". Retry in ${it}s." } ?: ".")
        CursorError.NotFound -> "Not found."
        CursorError.Network -> "Network error. Check connection."
        is CursorError.Unexpected -> error.message
    }

    fun agentStatus(status: AgentStatus): String = when (status) {
        AgentStatus.ACTIVE -> "Working"
        AgentStatus.IDLE -> "Idle"
        AgentStatus.ARCHIVED -> "Archived"
        AgentStatus.UNKNOWN -> "Unknown"
    }

    fun runStatus(status: RunStatus): String = when (status) {
        RunStatus.CREATING -> "Starting"
        RunStatus.RUNNING -> "Running"
        RunStatus.WAITING_FOR_BACKGROUND_WORK -> "Waiting"
        RunStatus.FINISHED -> "Finished"
        RunStatus.ERROR -> "Error"
        RunStatus.CANCELLED -> "Cancelled"
        RunStatus.EXPIRED -> "Expired"
        RunStatus.UNKNOWN -> "Unknown"
    }
}

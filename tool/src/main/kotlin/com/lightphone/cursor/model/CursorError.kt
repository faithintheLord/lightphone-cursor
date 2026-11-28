package com.lightphone.cursor.model

sealed class CursorError : Exception() {
    data object NotPaired : CursorError()
    data object Unauthorized : CursorError()
    data object Forbidden : CursorError()
    data object AgentBusy : CursorError()
    data class RateLimited(val retryAfterSeconds: Int?) : CursorError()
    data object NotFound : CursorError()
    data object Network : CursorError()
    data class Unexpected(val status: Int, val code: String?) : CursorError()

    override val message: String
        get() = when (this) {
            NotPaired -> "Not paired"
            Unauthorized -> "API key rejected"
            Forbidden -> "Not allowed for this account"
            AgentBusy -> "Agent is still working"
            is RateLimited -> "Rate limited" + (retryAfterSeconds?.let { "; retry in ${it}s" } ?: "")
            NotFound -> "Not found"
            Network -> "Network error"
            is Unexpected -> "Unexpected error ($status${code?.let { ", $it" } ?: ""})"
        }
}

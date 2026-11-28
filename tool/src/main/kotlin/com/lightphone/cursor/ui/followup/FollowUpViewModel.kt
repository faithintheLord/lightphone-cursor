package com.lightphone.cursor.ui.followup

import androidx.lifecycle.viewModelScope
import com.lightphone.cursor.CursorApp
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.ui.CursorMessages
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FollowUpUiState(
    val prompt: String = "",
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val sent: Boolean = false,
    val showEditor: Boolean = true,
    val editorSession: Int = 1,
)

class FollowUpViewModel(
    lightContext: SealedLightContext,
    private val agentId: AgentId,
) : LightViewModel<Unit>() {
    private val app = CursorApp.ensureInitialized(lightContext)
    private val _state = MutableStateFlow(FollowUpUiState())
    val state: StateFlow<FollowUpUiState> = _state.asStateFlow()

    override fun onBackPressed(): Boolean {
        if (!_state.value.showEditor) return false
        cancelEditor()
        return true
    }

    fun openEditor() {
        _state.update { it.copy(showEditor = true, editorSession = it.editorSession + 1) }
    }

    fun cancelEditor() {
        _state.update { it.copy(showEditor = false) }
    }

    fun submitEditor(raw: CharSequence) {
        val prompt = raw.toString().trim()
        _state.update { it.copy(prompt = prompt, showEditor = false, errorMessage = null) }
        if (prompt.isNotEmpty()) send(prompt)
    }

    fun send(promptOverride: String? = null) {
        if (_state.value.busy) return
        val prompt = (promptOverride ?: _state.value.prompt).trim()
        if (prompt.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter a follow-up.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, errorMessage = null, prompt = prompt) }
            try {
                app.api.followUp(agentId, prompt)
                _state.update { it.copy(busy = false, sent = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: CursorError) {
                _state.update { it.copy(busy = false, errorMessage = CursorMessages.error(e)) }
            }
        }
    }
}

package com.lightphone.cursor.ui.home

import androidx.lifecycle.viewModelScope
import com.lightphone.cursor.CursorApp
import com.lightphone.cursor.model.AgentSummary
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.ui.CursorMessages
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class HomeUiState(
    val isPaired: Boolean = false,
    val loading: Boolean = false,
    val agents: List<AgentSummary> = emptyList(),
    val errorMessage: String? = null,
)

class HomeViewModel(
    lightContext: SealedLightContext,
) : LightViewModel<Unit>() {
    private val app = CursorApp.ensureInitialized(lightContext)
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            app.auth.pairing.collectLatest { pairing ->
                val paired = pairing != null
                _state.value = _state.value.copy(isPaired = paired, agents = if (paired) _state.value.agents else emptyList())
                if (paired) refresh()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, errorMessage = null)
            try {
                val agents = app.api.listAgents()
                _state.value = _state.value.copy(loading = false, agents = agents, isPaired = true)
            } catch (e: CursorError) {
                _state.value = _state.value.copy(
                    loading = false,
                    errorMessage = CursorMessages.error(e),
                    isPaired = e !is CursorError.Unauthorized && e !is CursorError.NotPaired,
                )
            }
        }
    }
}

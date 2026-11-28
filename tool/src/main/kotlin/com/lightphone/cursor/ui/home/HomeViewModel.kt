package com.lightphone.cursor.ui.home

import androidx.lifecycle.viewModelScope
import com.lightphone.cursor.CursorApp
import com.lightphone.cursor.model.AgentSummary
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.ui.CursorMessages
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import com.thelightphone.sdk.SimpleLightScreen
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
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
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            app.auth.pairing.collectLatest { pairing ->
                refreshJob?.cancel()
                val paired = pairing != null
                _state.value = HomeUiState(
                    isPaired = paired,
                    agents = if (paired) _state.value.agents else emptyList(),
                )
                if (paired) refresh()
            }
        }
    }

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        if (_state.value.isPaired) refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (app.auth.pairing.first() == null) {
                _state.value = HomeUiState(isPaired = false)
                return@launch
            }
            _state.value = _state.value.copy(loading = true, errorMessage = null)
            try {
                val agents = app.api.listAgents()
                if (app.auth.pairing.first() == null) {
                    _state.value = HomeUiState(isPaired = false)
                    return@launch
                }
                _state.value = _state.value.copy(loading = false, agents = agents, isPaired = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: CursorError) {
                if (app.auth.pairing.first() == null || e is CursorError.Unauthorized || e is CursorError.NotPaired) {
                    _state.value = HomeUiState(
                        isPaired = false,
                        errorMessage = if (e is CursorError.Unauthorized || e is CursorError.NotPaired) {
                            CursorMessages.error(e)
                        } else {
                            null
                        },
                    )
                } else {
                    _state.value = _state.value.copy(
                        loading = false,
                        errorMessage = CursorMessages.error(e),
                        isPaired = true,
                    )
                }
            }
        }
    }
}

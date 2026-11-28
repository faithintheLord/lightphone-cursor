package com.lightphone.cursor.ui.account

import androidx.lifecycle.viewModelScope
import com.lightphone.cursor.CursorApp
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.Me
import com.lightphone.cursor.ui.CursorMessages
import com.lightphone.cursor.ui.newagent.NewAgentViewModel
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AccountUiState(
    val loading: Boolean = true,
    val me: Me? = null,
    val errorMessage: String? = null,
)

class AccountViewModel(
    lightContext: SealedLightContext,
) : LightViewModel<Unit>() {
    private val app = CursorApp.ensureInitialized(lightContext)
    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, errorMessage = null)
            try {
                val me = app.api.me()
                _state.value = AccountUiState(loading = false, me = me)
            } catch (e: CursorError) {
                _state.value = AccountUiState(loading = false, errorMessage = CursorMessages.error(e))
            }
        }
    }

    fun disconnect(onDone: () -> Unit) {
        viewModelScope.launch {
            NewAgentViewModel.clearRepoCache()
            app.auth.clear()
            onDone()
        }
    }
}

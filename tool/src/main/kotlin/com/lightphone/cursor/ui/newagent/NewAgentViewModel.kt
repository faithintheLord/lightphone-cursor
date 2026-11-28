package com.lightphone.cursor.ui.newagent

import androidx.lifecycle.viewModelScope
import com.lightphone.cursor.CursorApp
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.model.CreateAgentRequest
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.RepoRef
import com.lightphone.cursor.ui.CursorMessages
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class NewAgentEditor { Prompt, Repo }

data class NewAgentUiState(
    val prompt: String = "",
    val repoUrl: String? = null,
    val repos: List<RepoRef> = emptyList(),
    val reposNote: String? = null,
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val startedAgentId: AgentId? = null,
    val showEditor: Boolean = false,
    val editor: NewAgentEditor = NewAgentEditor.Prompt,
    val editorSession: Int = 0,
)

class NewAgentViewModel(
    lightContext: SealedLightContext,
) : LightViewModel<AgentId>() {
    private val app = CursorApp.ensureInitialized(lightContext)
    private val _state = MutableStateFlow(NewAgentUiState())
    val state: StateFlow<NewAgentUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { loadRepos() }
    }

    private suspend fun loadRepos() {
        cachedRepos?.let { repos ->
            _state.update {
                it.copy(
                    repos = repos,
                    reposNote = if (repos.isEmpty()) {
                        "No GitHub repos listed. Start without a repo, or enter a URL."
                    } else {
                        null
                    },
                )
            }
            return
        }
        reposMutex.withLock {
            cachedRepos?.let { repos ->
                _state.update {
                    it.copy(
                        repos = repos,
                        reposNote = if (repos.isEmpty()) {
                            "No GitHub repos listed. Start without a repo, or enter a URL."
                        } else {
                            null
                        },
                    )
                }
                return
            }
            try {
                val repos = app.api.listRepositories()
                cachedRepos = repos
                _state.update {
                    it.copy(
                        repos = repos,
                        reposNote = if (repos.isEmpty()) {
                            "No GitHub repos listed. Start without a repo, or enter a URL."
                        } else {
                            null
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: CursorError) {
                _state.update {
                    it.copy(
                        reposNote = "Could not load repos (${CursorMessages.error(e)}). Start without one or enter a URL.",
                    )
                }
            }
        }
    }

    override fun onBackPressed(): Boolean {
        if (!_state.value.showEditor) return false
        cancelEditor()
        return true
    }

    fun openEditor(editor: NewAgentEditor) {
        _state.update {
            it.copy(showEditor = true, editor = editor, editorSession = it.editorSession + 1)
        }
    }

    fun cancelEditor() {
        _state.update { it.copy(showEditor = false) }
    }

    fun submitEditor(raw: CharSequence) {
        val text = raw.toString().trim()
        when (_state.value.editor) {
            NewAgentEditor.Prompt -> _state.update {
                it.copy(prompt = text, showEditor = false, errorMessage = null)
            }
            NewAgentEditor.Repo -> _state.update {
                it.copy(repoUrl = text.ifBlank { null }, showEditor = false, errorMessage = null)
            }
        }
    }

    fun setRepoUrl(url: String?) {
        _state.update { it.copy(repoUrl = url?.ifBlank { null }, errorMessage = null) }
    }

    fun start() {
        if (_state.value.busy) return
        val prompt = _state.value.prompt.trim()
        if (prompt.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter a prompt.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, errorMessage = null) }
            try {
                val created = app.api.createAgent(
                    CreateAgentRequest(
                        prompt = prompt,
                        repoUrl = _state.value.repoUrl,
                    ),
                )
                _state.update { it.copy(busy = false, startedAgentId = created.agent.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: CursorError) {
                _state.update { it.copy(busy = false, errorMessage = CursorMessages.error(e)) }
            }
        }
    }

    fun consumeStarted() {
        _state.update { it.copy(startedAgentId = null) }
    }

    companion object {
        private val reposMutex = Mutex()
        @Volatile
        private var cachedRepos: List<RepoRef>? = null

        fun clearRepoCache() {
            cachedRepos = null
        }
    }
}

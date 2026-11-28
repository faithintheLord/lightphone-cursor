package com.lightphone.cursor.ui.newagent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.lightphone.cursor.ui.agent.AgentScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

class NewAgentScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, NewAgentViewModel>(sealedActivity) {
    override val viewModelClass = NewAgentViewModel::class.java
    override fun createViewModel() = NewAgentViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()
        val keyboardOptionsFlow = rememberKeyboardOptions()

        LaunchedEffect(state.startedAgentId) {
            val id = state.startedAgentId ?: return@LaunchedEffect
            viewModel.consumeStarted()
            navigateTo(screenFactory = { AgentScreen(it, id) })
        }

        LightTheme(colors = themeColors) {
            if (state.showEditor) {
                key(state.editorSession) {
                    val initial = when (state.editor) {
                        NewAgentEditor.Prompt -> state.prompt
                        NewAgentEditor.Repo -> state.repoUrl.orEmpty()
                    }
                    val textState = rememberTextFieldState(initial)
                    LightTextInputEditor(
                        title = when (state.editor) {
                            NewAgentEditor.Prompt -> "Prompt"
                            NewAgentEditor.Repo -> "Repo URL"
                        },
                        editorKey = state.editorSession,
                        keyboardOptionsFlow = keyboardOptionsFlow,
                        state = textState,
                        onSubmit = viewModel::submitEditor,
                        onBack = viewModel::cancelEditor,
                        submitIcon = LightIcons.SEND,
                        showBackButton = true,
                        modifier = Modifier.fillMaxSize().background(LightThemeTokens.colors.background),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                ) {
                    LightTopBar(
                        leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                        center = LightTopBarCenter.Text("New agent"),
                    )
                    LightScrollView(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 1f.gridUnitsAsDp()),
                    ) {
                        LightText("Prompt", LightTextVariant.Detail, lighten = true)
                        LightText(
                            text = state.prompt.ifBlank { "TAP TO ENTER" },
                            variant = LightTextVariant.Heading,
                            modifier = Modifier
                                .clickable { viewModel.openEditor(NewAgentEditor.Prompt) }
                                .padding(bottom = 1f.gridUnitsAsDp()),
                        )
                        LightText("Repo", LightTextVariant.Detail, lighten = true)
                        LightText(
                            text = state.repoUrl?.removePrefix("https://") ?: "None (optional)",
                            variant = LightTextVariant.Heading,
                            modifier = Modifier
                                .clickable { viewModel.openEditor(NewAgentEditor.Repo) }
                                .padding(bottom = 1f.gridUnitsAsDp()),
                        )
                        state.reposNote?.let {
                            LightText(it, LightTextVariant.Detail, lighten = true)
                        }
                        state.repos.take(12).forEach { repo ->
                            LightText(
                                repo.url.removePrefix("https://"),
                                LightTextVariant.Copy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .lightClickable { viewModel.setRepoUrl(repo.url) }
                                    .padding(vertical = 0.5f.gridUnitsAsDp()),
                            )
                        }
                        state.errorMessage?.let {
                            LightText(it, LightTextVariant.Copy, modifier = Modifier.padding(top = 1f.gridUnitsAsDp()))
                        }
                    }
                    LightBottomBar(
                        listOf(
                            LightBarButton.Text(if (state.busy) "…" else "START") {
                                if (!state.busy) viewModel.start()
                            },
                        ),
                    )
                }
            }
        }
    }
}

package com.lightphone.cursor.ui.followup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.lightphone.cursor.model.AgentId
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

class FollowUpScreen(
    sealedActivity: SealedLightActivity,
    private val agentId: AgentId,
) : LightScreen<Unit, FollowUpViewModel>(sealedActivity) {
    override val viewModelClass = FollowUpViewModel::class.java
    override fun createViewModel() = FollowUpViewModel(lightContext, agentId)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()
        val keyboardOptionsFlow = rememberKeyboardOptions()

        LaunchedEffect(state.sent) {
            if (state.sent) goBack()
        }

        LightTheme(colors = themeColors) {
            if (state.showEditor) {
                key(state.editorSession) {
                    val textState = rememberTextFieldState(state.prompt)
                    LightTextInputEditor(
                        title = "Follow-up",
                        editorKey = state.editorSession,
                        keyboardOptionsFlow = keyboardOptionsFlow,
                        state = textState,
                        onSubmit = viewModel::submitEditor,
                        onBack = { goBack() },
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
                        center = LightTopBarCenter.Text("Reply"),
                    )
                    LightText(
                        text = state.prompt.ifBlank { "TAP TO EDIT" },
                        variant = LightTextVariant.Heading,
                        modifier = Modifier
                            .padding(horizontal = 1f.gridUnitsAsDp())
                            .clickable { viewModel.openEditor() }
                            .padding(bottom = 1f.gridUnitsAsDp()),
                    )
                    state.errorMessage?.let {
                        LightText(
                            it,
                            LightTextVariant.Copy,
                            modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp()),
                        )
                    }
                    LightBottomBar(
                        listOf(
                            LightBarButton.Text(if (state.busy) "…" else "SEND") {
                                if (!state.busy) viewModel.send()
                            },
                        ),
                    )
                }
            }
        }
    }
}

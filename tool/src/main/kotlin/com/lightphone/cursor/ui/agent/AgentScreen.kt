package com.lightphone.cursor.ui.agent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.ui.CursorMessages
import com.lightphone.cursor.ui.followup.FollowUpScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

class AgentScreen(
    sealedActivity: SealedLightActivity,
    private val agentId: AgentId,
) : LightScreen<Unit, AgentViewModel>(sealedActivity) {
    override val viewModelClass = AgentViewModel::class.java
    override fun createViewModel() = AgentViewModel(lightContext, agentId)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()
        val title = state.agent?.summary?.name ?: "Agent"

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                    center = LightTopBarCenter.Text(title.take(18)),
                )
                LightScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 1f.gridUnitsAsDp()),
                ) {
                    when {
                        state.loading && state.agent == null -> {
                            LightText("Loading…", LightTextVariant.Copy)
                        }
                        state.errorMessage != null && state.agent == null -> {
                            LightText(state.errorMessage!!, LightTextVariant.Copy)
                        }
                        else -> {
                            val agent = state.agent!!
                            LightText(
                                CursorMessages.agentStatus(agent.summary.status),
                                LightTextVariant.Heading,
                            )
                            agent.repos.firstOrNull()?.let { repo ->
                                LightText(
                                    repo.url.removePrefix("https://"),
                                    LightTextVariant.Detail,
                                    lighten = true,
                                    modifier = Modifier.padding(top = 0.5f.gridUnitsAsDp()),
                                )
                            }
                            state.latestRun?.branches?.firstOrNull()?.let { branch ->
                                branch.branch?.let {
                                    LightText("Branch $it", LightTextVariant.Detail, lighten = true)
                                }
                                branch.prUrl?.let {
                                    LightText(it.removePrefix("https://"), LightTextVariant.Detail, lighten = true)
                                }
                            }
                            state.errorMessage?.let {
                                LightText(it, LightTextVariant.Copy, modifier = Modifier.padding(top = 0.75f.gridUnitsAsDp()))
                            }
                            LightText(
                                "Runs",
                                LightTextVariant.Heading,
                                modifier = Modifier.padding(top = 1f.gridUnitsAsDp()),
                            )
                            state.runs.forEach { run ->
                                LightText(
                                    CursorMessages.runStatus(run.summary.status),
                                    LightTextVariant.Copy,
                                    modifier = Modifier.padding(top = 0.75f.gridUnitsAsDp()),
                                )
                                val snippet = run.result?.trim().orEmpty()
                                if (snippet.isNotEmpty()) {
                                    LightText(
                                        snippet.take(600),
                                        LightTextVariant.Detail,
                                        lighten = true,
                                    )
                                }
                            }
                            if (state.runs.isEmpty()) {
                                LightText("No runs yet.", LightTextVariant.Copy)
                            }
                        }
                    }
                }
                val buttons = buildList {
                    add(LightBarButton.Text("REFRESH") { viewModel.refresh() })
                    if (state.canReply) {
                        add(
                            LightBarButton.Text("REPLY") {
                                navigateTo(screenFactory = { FollowUpScreen(it, agentId) })
                            },
                        )
                    }
                }
                LightBottomBar(buttons)
            }
        }
    }
}

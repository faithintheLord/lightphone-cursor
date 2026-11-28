package com.lightphone.cursor.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.model.AgentSummary
import com.lightphone.cursor.ui.CursorMessages
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightLazyScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

@Composable
fun HomeContent(
    state: HomeUiState,
    onScan: () -> Unit,
    onRefresh: () -> Unit,
    onNewAgent: () -> Unit,
    onOpenAgent: (AgentId) -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightThemeTokens.colors.background),
    ) {
        LightTopBar(center = LightTopBarCenter.Text("Cursor"))
        if (!state.isPaired) {
            LightText(
                text = "On a computer, open\n${CursorMessages.PAIR_PAGE_URL}\nPaste a Cursor API key, then scan the QR code.",
                variant = LightTextVariant.Copy,
                modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp(), vertical = 1f.gridUnitsAsDp()),
            )
            LightBottomBar(listOf(LightBarButton.Text("SCAN", onClick = onScan)))
        } else {
            LightLazyScrollView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 1f.gridUnitsAsDp()),
                uniformItemHeightGridUnits = 2.5f,
            ) {
                item {
                    LightText(
                        text = "Account",
                        variant = LightTextVariant.Heading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable(onClick = onAccount)
                            .padding(vertical = 0.75f.gridUnitsAsDp()),
                    )
                }
                if (state.loading && state.agents.isEmpty()) {
                    item {
                        LightText("Loading…", variant = LightTextVariant.Copy)
                    }
                }
                state.errorMessage?.let { message ->
                    item {
                        LightText(message, variant = LightTextVariant.Copy)
                    }
                }
                items(state.agents, key = { it.id.value }) { agent ->
                    AgentRow(agent = agent, onClick = { onOpenAgent(agent.id) })
                }
                if (!state.loading && state.agents.isEmpty() && state.errorMessage == null) {
                    item {
                        LightText(
                            "No cloud agents yet. Tap NEW.",
                            variant = LightTextVariant.Copy,
                            modifier = Modifier.padding(vertical = 0.75f.gridUnitsAsDp()),
                        )
                    }
                }
            }
            LightBottomBar(
                listOf(
                    LightBarButton.Text("REFRESH", onClick = onRefresh),
                    LightBarButton.Text("NEW", onClick = onNewAgent),
                ),
            )
        }
    }
}

@Composable
private fun AgentRow(agent: AgentSummary, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(vertical = 0.5f.gridUnitsAsDp()),
    ) {
        LightText(agent.name, variant = LightTextVariant.Heading)
        LightText(
            CursorMessages.agentStatus(agent.status),
            variant = LightTextVariant.Detail,
            lighten = true,
        )
    }
}

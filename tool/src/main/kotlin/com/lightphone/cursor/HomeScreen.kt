package com.lightphone.cursor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.lightphone.cursor.ui.account.AccountScreen
import com.lightphone.cursor.ui.agent.AgentScreen
import com.lightphone.cursor.ui.home.HomeContent
import com.lightphone.cursor.ui.home.HomeViewModel
import com.lightphone.cursor.ui.newagent.NewAgentScreen
import com.lightphone.cursor.ui.pair.PairQrScreen
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, HomeViewModel>(sealedActivity) {
    override val viewModelClass: Class<HomeViewModel> = HomeViewModel::class.java
    override fun createViewModel(): HomeViewModel = HomeViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()

        LightTheme(colors = themeColors) {
            HomeContent(
                state = state,
                onScan = { navigateTo(screenFactory = { PairQrScreen(it) }) },
                onRefresh = viewModel::refresh,
                onNewAgent = {
                    navigateTo(
                        screenFactory = { NewAgentScreen(it) },
                        resultCallback = { id ->
                            navigateTo(screenFactory = { AgentScreen(it, id) })
                        },
                    )
                },
                onOpenAgent = { id -> navigateTo(screenFactory = { AgentScreen(it, id) }) },
                onAccount = { navigateTo(screenFactory = { AccountScreen(it) }) },
            )
        }
    }
}

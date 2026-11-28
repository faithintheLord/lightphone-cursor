package com.lightphone.cursor.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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

class AccountScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, AccountViewModel>(sealedActivity) {
    override val viewModelClass = AccountViewModel::class.java
    override fun createViewModel() = AccountViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                    center = LightTopBarCenter.Text("Account"),
                )
                LightScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 1f.gridUnitsAsDp()),
                ) {
                    when {
                        state.loading -> LightText("Loading…", LightTextVariant.Copy)
                        state.errorMessage != null -> LightText(state.errorMessage!!, LightTextVariant.Copy)
                        else -> {
                            val me = state.me
                            LightText(me?.apiKeyName ?: "API key", LightTextVariant.Heading)
                            me?.userDisplayName?.let {
                                LightText(it, LightTextVariant.Copy, modifier = Modifier.padding(top = 0.5f.gridUnitsAsDp()))
                            }
                            me?.userEmail?.let {
                                LightText(it, LightTextVariant.Detail, lighten = true)
                            }
                            LightText(
                                "Revoke this key in the Cursor dashboard, then disconnect here.",
                                LightTextVariant.Detail,
                                lighten = true,
                                modifier = Modifier.padding(top = 1f.gridUnitsAsDp()),
                            )
                        }
                    }
                }
                LightBottomBar(
                    listOf(
                        LightBarButton.Text("DISCONNECT") {
                            viewModel.disconnect { goBack() }
                        },
                    ),
                )
            }
        }
    }
}

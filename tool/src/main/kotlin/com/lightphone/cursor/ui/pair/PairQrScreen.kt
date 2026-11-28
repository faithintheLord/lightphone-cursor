package com.lightphone.cursor.ui.pair

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lightphone.cursor.CursorApp
import com.lightphone.cursor.data.maskApiKey
import com.lightphone.cursor.data.parsePairingPayload
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.Pairing
import com.lightphone.cursor.ui.CursorMessages
import com.thelightphone.sdk.LightQrCodeScanner
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightFullscreenModal
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PairQrScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<Unit>(sealedActivity) {
    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        var pending by remember { mutableStateOf<String?>(null) }
        var confirm by remember { mutableStateOf<Pairing?>(null) }
        var saving by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        val app = remember { CursorApp.ensureInitialized(lightContext) }
        val scope = rememberCoroutineScope()

        LightTheme(colors = themeColors) {
            val awaiting = confirm
            if (awaiting != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                ) {
                    LightTopBar(
                        leftButton = LightBarButton.LightIcon(
                            icon = LightIcons.BACK,
                            onClick = {
                                if (!saving) {
                                    confirm = null
                                    pending = null
                                }
                            },
                        ),
                        center = LightTopBarCenter.Text("Confirm"),
                    )
                    LightText(
                        "Save this API key on the phone?",
                        LightTextVariant.Heading,
                        modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp(), vertical = 1f.gridUnitsAsDp()),
                    )
                    LightText(
                        maskApiKey(awaiting.apiKey.value),
                        LightTextVariant.Copy,
                        modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp()),
                    )
                    LightText(
                        "Only pair keys you created. Anyone with this key can start cloud agents.",
                        LightTextVariant.Detail,
                        lighten = true,
                        modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp(), vertical = 1f.gridUnitsAsDp()),
                    )
                    LightBottomBar(
                        listOf(
                            LightBarButton.Text("CANCEL") {
                                if (!saving) {
                                    confirm = null
                                    pending = null
                                }
                            },
                            LightBarButton.Text(if (saving) "…" else "SAVE") {
                                if (saving) return@Text
                                saving = true
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            app.pairingStore.save(awaiting)
                                            app.api.me()
                                        }
                                        goBack()
                                    } catch (e: CursorError) {
                                        if (e is CursorError.Unauthorized) {
                                            withContext(Dispatchers.IO) { app.pairingStore.clear() }
                                        }
                                        error = CursorMessages.error(e)
                                        confirm = null
                                        pending = null
                                        saving = false
                                    }
                                }
                            },
                        ),
                    )
                }
            } else {
                LightQrCodeScanner(
                    title = "Scan QR",
                    onScanned = { if (confirm == null && !saving) pending = it },
                    onBack = { goBack() },
                    modifier = Modifier.background(LightThemeTokens.colors.background),
                )
            }
        }
        error?.let { message ->
            LightFullscreenModal(message = message, onClose = { error = null })
        }

        LaunchedEffect(pending) {
            val raw = pending ?: return@LaunchedEffect
            if (confirm != null || saving) return@LaunchedEffect
            val parsed = parsePairingPayload(raw)
            parsed.fold(
                onSuccess = { pairing ->
                    confirm = pairing
                },
                onFailure = {
                    error = it.message ?: "Invalid QR code"
                    pending = null
                },
            )
        }
    }
}

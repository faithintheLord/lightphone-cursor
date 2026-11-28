package com.lightphone.cursor

import com.lightphone.cursor.data.CursorApi
import com.lightphone.cursor.data.CursorAuth
import com.lightphone.cursor.data.PairingStore
import com.thelightphone.sdk.SealedLightContext

class CursorApp private constructor(
    val pairingStore: PairingStore,
    val auth: CursorAuth,
    val api: CursorApi,
) {
    companion object {
        @Volatile
        private var instance: CursorApp? = null

        fun get(): CursorApp = instance ?: error("CursorApp not initialized")

        fun ensureInitialized(lightContext: SealedLightContext): CursorApp {
            return instance ?: synchronized(this) {
                instance ?: create(lightContext).also { instance = it }
            }
        }

        private fun create(lightContext: SealedLightContext): CursorApp {
            val pairingStore = PairingStore(lightContext.dataStore)
            val auth = CursorAuth(pairingStore)
            return CursorApp(pairingStore, auth, CursorApi(auth))
        }
    }
}

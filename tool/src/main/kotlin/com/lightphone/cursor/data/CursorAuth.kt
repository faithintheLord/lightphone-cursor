package com.lightphone.cursor.data

import com.lightphone.cursor.model.ApiKey
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.Pairing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

fun interface CredentialClear {
    suspend fun clear()
}

class CursorAuth(
    val pairing: Flow<Pairing?>,
    private val clearAction: CredentialClear,
) {
    constructor(pairingStore: PairingStore) : this(
        pairing = pairingStore.pairing,
        clearAction = CredentialClear { pairingStore.clear() },
    )

    suspend fun requireApiKey(): ApiKey {
        return pairing.first()?.apiKey ?: throw CursorError.NotPaired
    }

    suspend fun clear() {
        clearAction.clear()
    }
}

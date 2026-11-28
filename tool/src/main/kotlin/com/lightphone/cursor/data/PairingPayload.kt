package com.lightphone.cursor.data

import com.lightphone.cursor.model.ApiKey
import com.lightphone.cursor.model.Pairing
import kotlinx.serialization.Serializable

@Serializable
private data class PairingPayloadDto(
    val v: Int,
    val api_key: String,
)

object PairingLimits {
    const val MIN_KEY_LENGTH = 16
    const val MAX_KEY_LENGTH = 512
}

fun parsePairingPayload(raw: String): Result<Pairing> = runCatching {
    require(raw.length <= 8_192) { "QR payload too large" }
    val dto = cursorJson.decodeFromString<PairingPayloadDto>(raw.trim())
    require(dto.v == 1) { "Unsupported pairing version ${dto.v}" }
    val key = dto.api_key.trim()
    require(key.isNotEmpty()) { "Missing api_key" }
    require(key.length >= PairingLimits.MIN_KEY_LENGTH) { "API key looks too short" }
    require(key.length <= PairingLimits.MAX_KEY_LENGTH) { "API key looks too long" }
    require(!key.contains('\n') && !key.contains('\r')) { "Invalid api_key" }
    Pairing(ApiKey(key))
}

fun maskApiKey(key: String): String {
    if (key.length <= 12) return "••••"
    return key.take(8) + "…" + key.takeLast(4)
}

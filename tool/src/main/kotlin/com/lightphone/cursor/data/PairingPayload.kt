package com.lightphone.cursor.data

import com.lightphone.cursor.model.ApiKey
import com.lightphone.cursor.model.Pairing
import kotlinx.serialization.Serializable

@Serializable
private data class PairingPayloadDto(
    val v: Int,
    val api_key: String,
)

fun parsePairingPayload(raw: String): Result<Pairing> = runCatching {
    val dto = cursorJson.decodeFromString<PairingPayloadDto>(raw.trim())
    require(dto.v == 1) { "Unsupported pairing version ${dto.v}" }
    val key = dto.api_key.trim()
    require(key.isNotEmpty()) { "Missing api_key" }
    require(key.length >= 16) { "API key looks too short" }
    require(!key.contains('\n') && !key.contains('\r')) { "Invalid api_key" }
    Pairing(ApiKey(key))
}

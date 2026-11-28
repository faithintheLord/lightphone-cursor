package com.lightphone.cursor.data

import kotlinx.serialization.json.Json

internal val cursorJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = false
}

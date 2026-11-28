package com.lightphone.cursor

import com.lightphone.cursor.data.parsePairingPayload
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PairingPayloadTest {
    @Test
    fun acceptsV1Payload() {
        val key = "cursor_" + "a".repeat(40)
        val json = """{"v":1,"api_key":"$key"}"""
        val pairing = parsePairingPayload(json).getOrThrow()
        assertEquals(key, pairing.apiKey.value)
    }

    @Test
    fun rejectsWrongVersion() {
        val json = """{"v":2,"api_key":"${"x".repeat(20)}"}"""
        assertTrue(parsePairingPayload(json).isFailure)
    }

    @Test
    fun rejectsShortKey() {
        val json = """{"v":1,"api_key":"short"}"""
        assertTrue(parsePairingPayload(json).isFailure)
    }
}

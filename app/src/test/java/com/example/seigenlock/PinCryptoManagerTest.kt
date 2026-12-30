package com.example.seigenlock

import com.example.seigenlock.security.HexCodec
import com.example.seigenlock.security.PinCryptoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinCryptoManagerTest {
    private val manager = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)

    @Test
    fun hashAndVerify_correctPinReturnsTrue() {
        val record = manager.hashPin("482913")
        assertTrue(manager.verifyPin("482913", record))
        assertFalse(record.contains("482913"))
    }

    @Test
    fun hashAndVerify_wrongPinReturnsFalse() {
        val record = manager.hashPin("482913")
        assertFalse(manager.verifyPin("482914", record))
        assertFalse(manager.verifyPin("000000", record))
    }

    @Test
    fun hashPin_usesUniqueSaltEachTime() {
        val r1 = manager.hashPin("123456")
        val r2 = manager.hashPin("123456")
        assertNotEquals(r1, r2)
        assertTrue(manager.verifyPin("123456", r1))
        assertTrue(manager.verifyPin("123456", r2))
    }

    @Test
    fun verifyPin_invalidRecordReturnsFalse() {
        assertFalse(manager.verifyPin("123456", null))
        assertFalse(manager.verifyPin("123456", ""))
        assertFalse(manager.verifyPin("123456", "not-hex"))
    }

    @Test
    fun hexCodec_roundTripsBytes() {
        val raw = byteArrayOf(0x00, 0x0F, 0x7A.toByte(), 0xFF.toByte())
        val encoded = HexCodec.encode(raw)
        assertEquals("000f7aff", encoded)
        assertTrue(raw.contentEquals(HexCodec.decode(encoded)))
    }
}

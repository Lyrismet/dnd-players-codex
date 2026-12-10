package com.lyrismet.incadent.feature.campaign.domain.room

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomCodeTest {
    @Test
    fun `a new code is six characters of the alphabet`() {
        val random = Random(7)
        repeat(200) {
            val code = newRoomCode(random)
            assertEquals(ROOM_CODE_LENGTH, code.length)
            assertTrue(code.all { it in ROOM_CODE_ALPHABET }, code)
        }
    }

    @Test
    fun `the alphabet leaves out the characters that sound alike`() {
        assertTrue("01OI".none { it in ROOM_CODE_ALPHABET })
    }

    @Test
    fun `typed text becomes an upper case code without foreign characters`() {
        assertEquals("H7QM2P", normalizeRoomCode("h7q-m2p"))
        assertEquals("H7QM2P", normalizeRoomCode("h7q m2p zz"))
        assertEquals("H7Q", normalizeRoomCode("h7q0"))
    }

    @Test
    fun `a pasted text gives a code only when it holds one whole code`() {
        assertEquals("H7QM2P", roomCodeIn(" h7q-m2p\n"))
        assertNull(roomCodeIn("Заходите в комнату H7QM2P"))
        assertNull(roomCodeIn("H7QM2"))
        assertNull(roomCodeIn("H7QM20"))
    }

    @Test
    fun `days left round a started day up`() {
        val day = 24 * 60 * 60 * 1000L
        assertEquals(7, roomCodeDaysLeft(7 * day, 0))
        assertEquals(5, roomCodeDaysLeft(4 * day + 1, 0))
        assertEquals(0, roomCodeDaysLeft(0, day))
    }
}

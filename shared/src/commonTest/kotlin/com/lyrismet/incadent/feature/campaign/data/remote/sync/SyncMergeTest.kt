package com.lyrismet.incadent.feature.campaign.data.remote.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncMergeTest {
    @Test
    fun `a newer remote version wins and an older or equal one does not`() {
        assertTrue(remoteWins(localUpdatedAt = null, remoteUpdatedAt = 5))
        assertTrue(remoteWins(localUpdatedAt = 4, remoteUpdatedAt = 5))
        assertFalse(remoteWins(localUpdatedAt = 5, remoteUpdatedAt = 5))
        assertFalse(remoteWins(localUpdatedAt = 6, remoteUpdatedAt = 5))
    }

    @Test
    fun `hits of another player land on top of the local ones`() {
        // seen 20 and the device took 5, the server says another player took 3 more
        assertEquals(12, mergeCounter(local = 15, seen = 20, remote = 17))
    }

    @Test
    fun `a counter without a known start takes the remote value`() {
        assertEquals(9, mergeCounter(local = null, seen = 20, remote = 9))
        assertEquals(9, mergeCounter(local = 15, seen = null, remote = 9))
        assertNull(mergeCounter(local = 15, seen = 20, remote = null))
    }

    @Test
    fun `a counter goes out as the change since it was seen`() {
        assertEquals(-5, counterIncrement(local = 15, seen = 20))
        assertNull(counterIncrement(local = 15, seen = null))
        assertNull(counterIncrement(local = null, seen = 20))
    }

    @Test
    fun `a column becomes a camel case field`() {
        assertEquals("hpCurrent", fieldOf("hp_current"))
        assertEquals("name", fieldOf("name"))
        assertEquals("sessionNoteId", fieldOf("session_note_id"))
    }
}

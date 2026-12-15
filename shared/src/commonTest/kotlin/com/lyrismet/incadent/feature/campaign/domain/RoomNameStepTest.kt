package com.lyrismet.incadent.feature.campaign.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoomNameStepTest {
    @Test
    fun `the owner sends the new name of the campaign`() {
        assertEquals(RoomNameStep.Send("Пепел 2"), roomNameStep("Пепел 2", "Пепел", "boss", "boss"))
    }

    @Test
    fun `a member takes the name of the room`() {
        assertEquals(RoomNameStep.Take("Пепел 2"), roomNameStep("Пепел", "Пепел 2", "boss", "me"))
    }

    @Test
    fun `nothing happens while the names agree or the room has none`() {
        assertNull(roomNameStep("Пепел", "Пепел", "boss", "me"))
        assertNull(roomNameStep("Пепел", "", "boss", "me"))
    }
}

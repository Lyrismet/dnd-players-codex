package com.lyrismet.incadent.feature.campaign.data.remote.sync

import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncMomentsTest {
    private val moscow = TimeZone.of("Europe/Moscow")
    private val nicosia = TimeZone.of("Asia/Nicosia")

    @Test
    fun `a note written in Moscow reads on the clock of Nicosia`() {
        val sent = momentOut(JsonPrimitive("2026-12-15T14:38"), moscow)

        assertEquals(JsonPrimitive("2026-12-15T11:38:00Z"), sent)
        assertEquals(JsonPrimitive("2026-12-15T13:38"), momentIn(sent, nicosia))
    }

    @Test
    fun `a time sent before moments travelled is kept as it is`() {
        assertEquals(JsonPrimitive("2026-12-15T14:38"), momentIn(JsonPrimitive("2026-12-15T14:38"), nicosia))
    }

    @Test
    fun `an empty time stays empty both ways`() {
        assertEquals(JsonNull, momentOut(JsonNull, moscow))
        assertEquals(JsonNull, momentIn(JsonNull, nicosia))
    }
}

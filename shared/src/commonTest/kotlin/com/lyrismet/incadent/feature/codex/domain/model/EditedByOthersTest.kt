package com.lyrismet.incadent.feature.codex.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class EditedByOthersTest {
    private val lena = RecordEdit("lena", 1, "{}")
    private val loaded = mapOf("npc" to lena)

    @Test
    fun `the edits of the first load never light up`() {
        assertEquals(emptySet(), editedByOthers(null, loaded, "me"))
    }

    @Test
    fun `a new or newer edit by someone else lights up and an unchanged one does not`() {
        val after = loaded + ("quest" to RecordEdit("dima", 2, "{}")) + ("place" to lena)

        assertEquals(setOf("quest", "place"), editedByOthers(loaded, after, "me"))
        assertEquals(setOf("npc"), editedByOthers(loaded, mapOf("npc" to lena.copy(editedAt = 3)), "me"))
    }

    @Test
    fun `my own edit and an edit outside a room do not light up`() {
        val after = mapOf("npc" to RecordEdit("me", 3, "{}"))

        assertEquals(emptySet(), editedByOthers(loaded, after, "me"))
        assertEquals(emptySet(), editedByOthers(emptyMap(), loaded, null))
    }
}

package com.lyrismet.incadent.feature.campaign.domain

import com.lyrismet.incadent.feature.campaign.domain.model.RoomParticipant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoomPeopleTest {
    private val owner = RoomParticipant("u1", "Аня", isOwner = true, isMe = true)
    private val closed = RoomParticipant("u2", "Дима", allowEdits = false)
    private val open = RoomParticipant("u3", "Лена", characterKey = "k3", signByCharacter = true)
    private val gone = RoomParticipant("u4", "Кирилл", left = true)
    private val people = RoomPeople(listOf(owner, closed, open, gone), mapOf("k3" to "Мира"))

    @Test
    fun `a note of someone who closed editing cannot be edited`() {
        assertFalse(people.canEdit("u2"))
        assertTrue(people.canEdit("u3"))
    }

    @Test
    fun `an own note and a note without an author are always editable`() {
        assertTrue(people.canEdit("u1"))
        assertTrue(people.canEdit(""))
    }

    @Test
    fun `only the owner deletes the notes of a member who left`() {
        assertTrue(people.canDelete("u4"))
        assertFalse(people.canDelete("u3"))
        assertFalse(RoomPeople(listOf(open.copy(isMe = true), gone)).canDelete("u4"))
    }

    @Test
    fun `a player signing by character is named after the character`() {
        assertEquals("Мира", people.nameOf("u3"))
        assertEquals("Дима", people.nameOf("u2"))
        assertEquals("", people.nameOf("nobody"))
    }

    @Test
    fun `a color does not depend on the order of the members`() {
        val reversed = RoomPeople(listOf(gone, open, closed, owner))
        listOf("u1", "u2", "u3", "u4").forEach { assertEquals(people.colorIndexOf(it), reversed.colorIndexOf(it)) }
    }

    @Test
    fun `the characters of the other members are taken and the own one and the one of a member who left are not`() {
        val mine = owner.copy(characterKey = "k1")
        val left = gone.copy(characterKey = "k4")
        assertEquals(setOf("k3"), RoomPeople(listOf(mine, closed, open, left)).takenCharacterKeys)
    }
}

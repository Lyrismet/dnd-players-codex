package com.lyrismet.incadent.feature.session.presentation.detail

import com.lyrismet.incadent.feature.campaign.domain.RoomPeople
import com.lyrismet.incadent.feature.campaign.domain.model.RoomParticipant
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val moment = LocalDateTime(2026, 1, 1, 12, 0)

class EntryAuthorshipTest {
    private val people =
        RoomPeople(
            listOf(
                RoomParticipant("me", "Аня", isOwner = true, isMe = true),
                RoomParticipant("dima", "Дима", allowEdits = false),
                RoomParticipant("lena", "Лена"),
            ),
        )

    private fun note(
        id: Long,
        author: String,
        editedBy: String = "",
        edited: Boolean = false,
    ) = SessionEntry(id, 1, moment, "text", edited = edited, authorUid = author, editedBy = editedBy)

    @Test
    fun `a name is shown only where the author changes and my own note counts`() {
        val result =
            entryAuthorship(listOf(note(1, "me"), note(2, ""), note(3, "dima"), note(4, "dima"), note(5, "me")), people)

        assertEquals("Аня", result.getValue(1).authorName)
        assertNull(result.getValue(2).authorName)
        assertEquals("Дима", result.getValue(3).authorName)
        assertNull(result.getValue(4).authorName)
        assertEquals("Аня", result.getValue(5).authorName)
    }

    @Test
    fun `a note closed by its author cannot be edited but its edit mark is theirs to read`() {
        val result = entryAuthorship(listOf(note(1, "dima")), people).getValue(1)

        assertEquals(false, result.canEdit)
        assertEquals(false, result.canDelete)
    }

    @Test
    fun `the editor is named only when someone else changed the note last`() {
        val result =
            entryAuthorship(
                listOf(
                    note(1, "me", editedBy = "lena", edited = true),
                    note(2, "lena", editedBy = "me", edited = true),
                    note(3, "me", editedBy = "lena", edited = false),
                ),
                people,
            )

        assertEquals("Лена", result.getValue(1).editorName)
        assertNull(result.getValue(2).editorName)
        assertNull(result.getValue(3).editorName)
    }

    @Test
    fun `a campaign of this device has no authorship at all`() {
        assertTrue(entryAuthorship(listOf(note(1, "")), null).isEmpty())
    }

    @Test
    fun `the sheet of the last edit holds both versions and is closed without one`() {
        val entries = listOf(note(1, "lena", editedBy = "lena", edited = true).copy(body = "a b", previousBody = "a c"))

        val sheet = checkNotNull(lastEditSheet(entries, 1, people))

        assertEquals("Лена", sheet.editorName)
        assertTrue(sheet.now.any { it.changed && it.text.trim() == "b" })
        assertTrue(sheet.was.any { it.changed && it.text.trim() == "c" })
        assertNull(lastEditSheet(listOf(note(2, "me")), 2, people))
    }
}

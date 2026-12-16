package com.lyrismet.incadent.feature.session.presentation.detail

import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

private val moment = LocalDateTime(2026, 1, 1, 12, 0)

class RemoteNotesTest {
    private fun note(
        id: Long,
        author: String,
        body: String = "text",
        editedBy: String = "",
    ) = SessionEntry(id, 1, moment, body, authorUid = author, editedBy = editedBy)

    private val feed = listOf(note(1, "me"), note(2, "dima"))

    @Test
    fun `the notes of the first load never light up`() {
        assertEquals(RemoteNotes(), remoteNotes(null, feed, "me"))
    }

    @Test
    fun `a note another player added arrives and mine or an unsent one does not`() {
        val after = feed + note(3, "dima") + note(4, "me") + note(5, "")

        assertEquals(setOf(3L), remoteNotes(feed, after, "me").added)
    }

    @Test
    fun `a text another player rewrote is marked with the editor`() {
        val after = listOf(note(1, "me", "new", editedBy = "lena"), note(2, "dima", "mine now"))

        assertEquals(mapOf(1L to "lena"), remoteNotes(feed, after, "me").edited)
    }

    @Test
    fun `my own edit and a change that keeps the text are not remote`() {
        val after = listOf(note(1, "me", "new", editedBy = "me"), note(2, "dima", editedBy = "dima"))

        assertEquals(RemoteNotes(), remoteNotes(feed, after, "me"))
    }

    @Test
    fun `outside a room nothing is remote`() {
        assertEquals(RemoteNotes(), remoteNotes(feed, feed + note(3, "dima"), null))
    }

    @Test
    fun `the mark of a note tells arrived from rewritten`() {
        val remote = RemoteNotes(added = setOf(3), edited = mapOf(1L to "lena"))

        assertEquals(RemoteMark.Arrived, remote.markOf(3))
        assertEquals(RemoteMark.Rewritten, remote.markOf(1))
        assertEquals(RemoteMark.None, remote.markOf(2))
    }
}

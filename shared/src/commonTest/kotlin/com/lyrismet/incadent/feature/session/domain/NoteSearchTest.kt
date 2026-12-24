package com.lyrismet.incadent.feature.session.domain

import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.mention.domain.MentionEntity
import com.lyrismet.incadent.feature.mention.domain.MentionIndex
import com.lyrismet.incadent.feature.mention.domain.MentionSegment
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun at(
    day: Int,
    hour: Int = 20,
) = LocalDateTime(2026, 1, day, hour, 0)

private val first = SessionNote(1, "Ворота", at(1), at(1, 23))
private val second = SessionNote(2, "Трактир", at(10), at(12))
private val grimm = MentionEntity.NpcMention(5, "Гримм Серый", NpcStatus.FRIEND, NpcLifeState.ALIVE)
private val index = MentionIndex(listOf(grimm))

class NoteSearchTest {
    private fun found(
        query: String,
        vararg entries: SessionEntry,
        fightDays: Map<Long, List<LocalDate>> = emptyMap(),
    ) = searchNotes(NoteQuery(query), listOf(first, second), entries.toList(), index, fightDays)

    private fun finds(
        query: String,
        body: String,
    ) = found(query, SessionEntry(1, 1, at(1), body)).isNotEmpty()

    private fun textOf(
        query: String,
        body: String,
    ) = found(query, SessionEntry(1, 1, at(1), body))
        .single()
        .notes
        .single()
        .segments
        .joinToString(" ") { segment ->
            when (segment) {
                is MentionSegment.Text -> segment.text
                is MentionSegment.Mention -> "[${segment.entity.name}]"
                is MentionSegment.AutoMatch -> segment.text
            }
        }

    @Test
    fun `a query is found at the start of a word only`() {
        assertTrue(finds("трак", "Спросили: «Трактирщик где?»"))
        assertFalse(finds("тирщик", "Спросили: «Трактирщик где?»"))
    }

    @Test
    fun `case does not matter and yo equals ye both ways`() {
        assertTrue(finds("ТЕМНЫЙ", "тёмный лес"))
        assertTrue(finds("тёмный", "Темный лес"))
    }

    @Test
    fun `every word of the query has to be in the note in any order`() {
        assertTrue(finds("ключ трак", "У трактирщика есть ключ"))
        assertFalse(finds("ключ меч", "У трактирщика есть ключ"))
    }

    @Test
    fun `a query without letters or digits finds nothing`() {
        assertFalse(finds("?!", "Кто это?!"))
    }

    @Test
    fun `a mention is found by the name its record has now and not by the one in the note`() {
        assertTrue(finds("гримм", "Пришёл @[Старый_стражник|n:5]"))
        assertTrue(finds("серый", "Пришёл @[Старый_стражник|n:5]"))
        assertFalse(finds("стражник", "Пришёл @[Старый_стражник|n:5]"))
        assertTrue(finds("гримм пришел", "Пришёл @[Старый_стражник|n:5]"))
    }

    @Test
    fun `a mention of a deleted record is found by the name left in the note`() {
        assertTrue(finds("ильва", "Ушла @[Сестра_Ильва|n:99]"))
    }

    @Test
    fun `the notes come by session and day with the newest session on top`() {
        val days =
            found(
                "ключ",
                SessionEntry(1, 1, at(1), "ключ"),
                SessionEntry(2, 2, at(11, 22), "ключ снова"),
                SessionEntry(3, 2, at(11, 21), "ключ"),
                SessionEntry(4, 2, at(10), "ключ"),
                SessionEntry(5, 2, at(10), "без него"),
            )

        assertEquals(listOf(2L to 1, 2L to 2, 1L to 1), days.map { it.sessionId to it.day })
        assertEquals(listOf(listOf(4L), listOf(3L, 2L), listOf(1L)), days.map { day -> day.notes.map { it.entryId } })
    }

    @Test
    fun `a day with only a fight still takes its number`() {
        val days =
            found(
                "ключ",
                SessionEntry(1, 2, at(12), "ключ"),
                fightDays = mapOf(2L to listOf(LocalDate(2026, 1, 11))),
            )

        assertEquals(3, days.single().day)
    }

    @Test
    fun `the whole found word is marked`() {
        assertEquals(listOf(1..11), NoteQuery("трактирщик").matchesIn("«трактирщика»"))
        assertEquals(emptyList(), NoteQuery("трак").matchesIn("ключ"))
    }

    @Test
    fun `a short note is shown whole`() {
        assertEquals("Ключ у [Гримм Серый] дома", textOf("ключ", "Ключ у @[Гримм|n:5]\nдома"))
    }

    @Test
    fun `a long note is cut between words around the match`() {
        val filler = "слово ".repeat(40)

        val text = textOf("ключ", "$filler ключ $filler")

        assertTrue(text.startsWith("…слово "))
        assertTrue(text.endsWith(" слово…"))
        assertTrue(" ключ " in text)
        assertTrue(text.length <= 142)
    }

    @Test
    fun `a mention at the edge of a cut note stays whole`() {
        val filler = "слово ".repeat(40)

        assertTrue(textOf("гримм", "Тут @[Гримм|n:5] $filler").startsWith("Тут [Гримм Серый] слово"))
        assertTrue(textOf("гримм", "$filler @[Гримм|n:5]").endsWith("слово [Гримм Серый]"))
    }
}

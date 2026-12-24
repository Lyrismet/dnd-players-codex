package com.lyrismet.incadent.feature.session.domain

import com.lyrismet.incadent.core.format.foldForSearch
import com.lyrismet.incadent.feature.mention.domain.MentionIndex
import com.lyrismet.incadent.feature.mention.domain.MentionSegment
import com.lyrismet.incadent.feature.mention.domain.parseMentions
import com.lyrismet.incadent.feature.mention.domain.shownText
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private const val EXCERPT_LENGTH = 140
private const val EXCERPT_LEAD = 40
private const val ELLIPSIS = "…"

/** the words typed into the notes search, each one is looked for at the start of a word */
data class NoteQuery(
    private val needles: List<String>,
) {
    constructor(text: String) : this(text.foldedWords())

    /** the whole words of [text] that begin with one of the typed ones */
    fun matchesIn(text: String): List<IntRange> =
        text.wordRanges().filter { range ->
            val word = text.substring(range).foldForSearch()
            needles.any(word::startsWith)
        }

    /** whether every typed word is found somewhere in [texts] */
    internal fun matchesAll(texts: List<String>): Boolean {
        val words = texts.flatMap { it.foldedWords() }
        return needles.isNotEmpty() && needles.all { needle -> words.any { it.startsWith(needle) } }
    }
}

/** a note the search found, [segments] are its text cut around the first match */
data class FoundNote(
    val entryId: Long,
    val createdAt: LocalDateTime,
    val segments: List<MentionSegment>,
)

/** the found notes of one day of a session, [day] counts from 1 as in the feed of the session */
data class FoundDay(
    val sessionId: Long,
    val day: Int,
    val notes: List<FoundNote>,
)

/** the notes that hold every word of [query], a mention is read by the name its record has now, newest session first */
fun searchNotes(
    query: NoteQuery,
    sessions: List<SessionNote>,
    entries: List<SessionEntry>,
    index: MentionIndex,
    fightDays: Map<Long, List<LocalDate>> = emptyMap(),
): List<FoundDay> {
    val entriesBySession = entries.groupBy { it.sessionNoteId }
    val order = sessions.chronologicalIndex()
    return sessions.sortedByDescending { order[it.id] }.flatMap { session ->
        val sessionEntries = entriesBySession[session.id].orEmpty()
        val days =
            sessionDays(
                session.sessionDate.date,
                sessionEntries.map { it.createdAt.date } + fightDays[session.id].orEmpty(),
            )
        sessionEntries
            .mapNotNull { it.find(query, index) }
            .sortedBy { it.createdAt }
            .groupBy { it.createdAt.date }
            .map { (date, notes) -> FoundDay(session.id, days.indexOf(date) + 1, notes) }
    }
}

/** the calendar days of a session in order, the place of a day here is its number in the feed */
fun sessionDays(
    start: LocalDate?,
    days: List<LocalDate>,
): List<LocalDate> = (listOfNotNull(start) + days).distinct().sorted()

private fun SessionEntry.find(
    query: NoteQuery,
    index: MentionIndex,
): FoundNote? {
    val segments = parseMentions(body, index)
    return if (query.matchesAll(segments.map { it.shownText() })) {
        FoundNote(id, createdAt, segments.excerpt(query))
    } else {
        null
    }
}

// cut between words, so neither a word nor a mention is ever split
private fun List<MentionSegment>.excerpt(query: NoteQuery): List<MentionSegment> {
    val pieces =
        flatMap { segment ->
            if (segment is MentionSegment.Text) {
                segment.text
                    .split(' ', '\n')
                    .filter { it.isNotEmpty() }
                    .map(MentionSegment::Text)
            } else {
                listOf(segment)
            }
        }
    val lengths = pieces.map { it.shownText().length + 1 }
    if (lengths.sum() <= EXCERPT_LENGTH) return pieces
    val hit = pieces.indexOfFirst { query.matchesIn(it.shownText()).isNotEmpty() }
    var start = hit
    var lead = 0
    while (start > 0 && lead + lengths[start - 1] <= EXCERPT_LEAD) lead += lengths[--start]
    var end = hit + 1
    var total = lead + lengths[hit]
    while (end < pieces.size && total + lengths[end] <= EXCERPT_LENGTH) total += lengths[end++]
    var shown = pieces.subList(start, end).toList()
    if (start > 0) shown = shown.first().withEllipsis(before = true) + shown.drop(1)
    if (end < pieces.size) shown = shown.dropLast(1) + shown.last().withEllipsis(before = false)
    return shown
}

// sticks to a word, beside a mention it stands on its own
private fun MentionSegment.withEllipsis(before: Boolean): List<MentionSegment> =
    when {
        this is MentionSegment.Text -> listOf(MentionSegment.Text(if (before) ELLIPSIS + text else text + ELLIPSIS))
        before -> listOf(MentionSegment.Text(ELLIPSIS), this)
        else -> listOf(this, MentionSegment.Text(ELLIPSIS))
    }

private fun String.foldedWords(): List<String> = wordRanges().map { substring(it).foldForSearch() }

private fun String.wordRanges(): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    var start = -1
    forEachIndexed { index, char ->
        if (char.isLetterOrDigit()) {
            if (start < 0) start = index
        } else if (start >= 0) {
            ranges += start until index
            start = -1
        }
    }
    if (start >= 0) ranges += start until length
    return ranges
}

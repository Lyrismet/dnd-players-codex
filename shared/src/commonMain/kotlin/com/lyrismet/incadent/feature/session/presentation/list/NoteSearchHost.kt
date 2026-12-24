package com.lyrismet.incadent.feature.session.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.lyrismet.incadent.core.debounce.rememberDebounced
import com.lyrismet.incadent.core.format.toDisplayTime
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.mention.domain.MentionIndex
import com.lyrismet.incadent.feature.session.domain.NoteQuery
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.searchNotes
import com.lyrismet.incadent.feature.session.domain.sessionNumberLabels
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * the notes that answer [query] once the typing settles, nothing is searched while the field is not [available].
 * [entries] are null until they arrive
 */
@Composable
@Suppress("LongParameterList")
internal fun rememberNoteSearch(
    query: String,
    available: Boolean,
    sessions: List<SessionNote>,
    entries: List<SessionEntry>?,
    index: MentionIndex,
    numbering: SessionNumbering,
    combats: CombatRepository,
): NoteSearchState {
    val typed = query.trim()
    val settled = rememberDebounced(typed) { it.isEmpty() }
    // a query kept from before is settled at once, so coming back from a note does not wait again
    val searching = available && typed.isNotEmpty() && settled.isNotEmpty()
    // a day of the feed can hold a fight and no note, it still takes a number
    val fightDaysFlow =
        remember(combats, searching) {
            if (searching) {
                combats.observeAll().map { all ->
                    all
                        .filter { it.outcome != null }
                        .groupBy({ it.sessionNoteId }, { it.finishedAt?.date })
                        .mapNotNull { (id, days) -> id?.let { it to days.filterNotNull() } }
                        .toMap()
                }
            } else {
                flowOf(null)
            }
        }
    val fightDays by fightDaysFlow.collectAsState(initial = null)
    val results =
        remember(searching, settled, sessions, entries, index, numbering, fightDays) {
            val days = fightDays
            // without the fights a note could show a wrong day first
            if (searching && entries != null && days != null) {
                search(settled, sessions, entries, index, numbering, days)
            } else {
                null
            }
        }
    return NoteSearchState(
        available = available,
        query = if (available) query else "",
        results = results,
        isLoading = searching && results == null,
    )
}

@Suppress("LongParameterList")
private fun search(
    query: String,
    sessions: List<SessionNote>,
    entries: List<SessionEntry>,
    index: MentionIndex,
    numbering: SessionNumbering,
    fightDays: Map<Long, List<LocalDate>>,
): NoteSearchResults {
    val words = NoteQuery(query)
    val labels = sessions.sessionNumberLabels(numbering)
    val titles = sessions.associate { it.id to it.title }
    val days =
        searchNotes(words, sessions, entries, index, fightDays).map { found ->
            FoundDayItem(
                sessionId = found.sessionId,
                numberLabel = labels.getValue(found.sessionId),
                title = titles.getValue(found.sessionId),
                day = found.day,
                notes =
                    found.notes.map { FoundNoteItem(it.entryId, it.createdAt.toDisplayTime(), it.segments) },
            )
        }
    return NoteSearchResults(query, words, days)
}

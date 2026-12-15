package com.lyrismet.incadent.feature.session.presentation.detail

import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime

private val FIXED_MOMENT = LocalDateTime(2026, 1, 1, 12, 0)

/** an in-memory entry store that numbers new entries and records nothing else - enough for controller tests */
internal class FakeSessionEntryRepository(
    initial: List<SessionEntry> = emptyList(),
) : SessionEntryRepository {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    val all: List<SessionEntry> get() = items.value

    /** makes the next add or update throw, like a failed disk write */
    var failWrites = false

    override fun observeForSession(sessionNoteId: Long): Flow<List<SessionEntry>> =
        items.map { list -> list.filter { it.sessionNoteId == sessionNoteId } }

    override fun observeAll(): Flow<List<SessionEntry>> = items

    override suspend fun add(
        sessionNoteId: Long,
        body: String,
    ): Long {
        check(!failWrites) { "write failed" }
        val id = nextId++
        items.value = items.value + SessionEntry(id, sessionNoteId, FIXED_MOMENT, body, mentionCheck = true)
        return id
    }

    override suspend fun restore(entry: SessionEntry): Long {
        items.value = items.value + entry
        return entry.id
    }

    override suspend fun update(
        id: Long,
        body: String,
    ) {
        check(!failWrites) { "write failed" }
        items.value =
            items.value.map {
                if (it.id ==
                    id
                ) {
                    it.copy(body = body, edited = true, previousBody = it.body, editedBy = "")
                } else {
                    it
                }
            }
    }

    override suspend fun revertToPrevious(id: Long) {
        items.value =
            items.value.map { entry ->
                val previous = entry.previousBody
                if (entry.id == id && previous != null) {
                    entry.copy(body = previous, previousBody = entry.body, edited = true, editedBy = "")
                } else {
                    entry
                }
            }
    }

    override suspend fun rewriteBody(
        id: Long,
        body: String,
    ) {
        items.value = items.value.map { if (it.id == id) it.copy(body = body) else it }
    }

    override suspend fun setMentionCheck(
        id: Long,
        check: Boolean,
    ) {
        items.value = items.value.map { if (it.id == id) it.copy(mentionCheck = check) else it }
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    /** a note written in by the sync, the version of another device replaces the one here or joins the feed */
    fun receive(entry: SessionEntry) {
        items.value = items.value.filterNot { it.id == entry.id } + entry
    }
}

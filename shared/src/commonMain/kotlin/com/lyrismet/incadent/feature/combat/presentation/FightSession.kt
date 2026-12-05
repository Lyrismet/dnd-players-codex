package com.lyrismet.incadent.feature.combat.presentation

import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime

/** the session a finished fight goes to - the one it has, the live one, or a new live one named [title] */
internal suspend fun SessionNoteRepository.sessionForFight(
    current: Long?,
    title: String,
    now: LocalDateTime,
): Long =
    current
        ?: observeAll().first().firstOrNull { it.isLive }?.id
        ?: upsert(SessionNote(0, title, now, null)).also { makeOnlyLive(it, now) }

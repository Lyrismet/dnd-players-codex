package com.lyrismet.incadent.feature.session.domain.model

import kotlinx.datetime.LocalDateTime

/** one timestamped note in a session's feed - text only for now, combat/audio entries come later */
data class SessionEntry(
    val id: Long,
    val sessionNoteId: Long,
    val createdAt: LocalDateTime,
    val body: String,
    // set once the note has been edited after it was sent, shown as "изм." in the feed
    val edited: Boolean = false,
    // set when the note was sent or edited and its codex-name matches were not decided yet
    val mentionCheck: Boolean = false,
    val originId: String = "",
    // the account that wrote the note, empty in a campaign of this device and until the first sync stamps it
    val authorUid: String = "",
    // the account whose edit the text holds, empty while the edit is the author's own or not sent yet
    val editedBy: String = "",
    // the one version the last edit replaced
    val previousBody: String? = null,
)

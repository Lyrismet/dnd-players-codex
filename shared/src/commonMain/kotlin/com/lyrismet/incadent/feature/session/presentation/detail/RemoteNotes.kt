package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.Immutable
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry

/** the notes another player added or rewrote since the feed was last loaded, an edit keeps the editor's account */
@Immutable
data class RemoteNotes(
    val added: Set<Long> = emptySet(),
    val edited: Map<Long, String> = emptyMap(),
)

/** how a note of the feed came to change just now, the motion plays only for the change of another player */
enum class RemoteMark { None, Arrived, Rewritten }

/** what someone other than [myUid] changed from [before] to [after], nothing on the first load or outside a room */
internal fun remoteNotes(
    before: List<SessionEntry>?,
    after: List<SessionEntry>,
    myUid: String?,
): RemoteNotes {
    if (before == null || myUid.isNullOrEmpty()) return RemoteNotes()
    val old = before.associateBy { it.id }
    val byOther = { uid: String -> uid.isNotEmpty() && uid != myUid }
    return RemoteNotes(
        added = after.filter { it.id !in old && byOther(it.authorUid) }.mapTo(mutableSetOf()) { it.id },
        edited =
            after
                .filter { entry ->
                    old[entry.id]?.body.let { it != null && it != entry.body } && byOther(entry.editedBy)
                }.associate { it.id to it.editedBy },
    )
}

internal fun RemoteNotes.markOf(id: Long): RemoteMark =
    when (id) {
        in added -> RemoteMark.Arrived
        in edited -> RemoteMark.Rewritten
        else -> RemoteMark.None
    }

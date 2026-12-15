package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.Immutable
import com.lyrismet.incadent.core.format.toDisplayTime
import com.lyrismet.incadent.feature.campaign.domain.RoomPeople
import com.lyrismet.incadent.feature.mention.domain.plainMentionText
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.wordDiff

/** what a note shows and allows because it sits in a room, the defaults are a note of a campaign of this device */
@Immutable
data class EntryAuthorship(
    // the name under the time, only where the author changed from the note above
    val authorName: String? = null,
    val authorColor: Int = 0,
    // the name after the text when someone else changed it last
    val editorName: String? = null,
    val canEdit: Boolean = true,
    val canDelete: Boolean = true,
)

/** the authorship of every note of [entries], which come in the order of the feed */
internal fun entryAuthorship(
    entries: List<SessionEntry>,
    people: RoomPeople?,
): Map<Long, EntryAuthorship> {
    if (people == null) return emptyMap()
    var previousAuthor: String? = null
    return entries.associate { entry ->
        val author = entry.authorUid.ifEmpty { people.myUid }
        val changed = author != previousAuthor
        previousAuthor = author
        val editor = entry.editedBy.takeIf { entry.edited && it.isNotEmpty() && it != people.myUid }
        entry.id to
            EntryAuthorship(
                authorName = people.nameOf(author).takeIf { changed && it.isNotEmpty() },
                authorColor = people.colorIndexOf(author),
                editorName = editor?.let(people::nameOf)?.takeIf { it.isNotEmpty() },
                canEdit = people.canEdit(entry.authorUid),
                canDelete = people.canDelete(entry.authorUid),
            )
    }
}

/** the sheet of the note [entryId], null while it is closed or the note has no earlier version to show */
internal fun lastEditSheet(
    entries: List<SessionEntry>,
    entryId: Long?,
    people: RoomPeople?,
    editingId: Long? = null,
): LastEditSheetState? {
    val entry = entries.find { it.id == entryId }
    val previous = entry?.previousBody
    if (entry == null || previous == null) return null
    val diff = wordDiff(plainMentionText(previous), plainMentionText(entry.body))
    return LastEditSheetState(
        entryId = entry.id,
        editorName = people?.nameOf(entry.editedBy).orEmpty(),
        authorName = people?.nameOf(entry.authorUid.ifEmpty { people.myUid }).orEmpty(),
        timeLabel = entry.createdAt.toDisplayTime(),
        now = diff.new,
        was = diff.old,
        canRevert = people?.canEdit(entry.authorUid) != false,
        whileEditing = editingId == entry.id,
    )
}

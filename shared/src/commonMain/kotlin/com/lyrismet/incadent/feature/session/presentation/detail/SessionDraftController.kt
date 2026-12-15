package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.MutableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.lyrismet.incadent.core.format.toDisplayTime
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.mention.domain.MentionIndex
import com.lyrismet.incadent.feature.mention.domain.displayMentionText
import com.lyrismet.incadent.feature.mention.domain.insertMentionAt
import com.lyrismet.incadent.feature.mention.domain.insertMentionTrigger
import com.lyrismet.incadent.feature.mention.domain.linkTypedMentions
import com.lyrismet.incadent.feature.mention.domain.markUnlinkedMentions
import com.lyrismet.incadent.feature.mention.domain.typedQuantityEdit
import com.lyrismet.incadent.feature.mention.domain.unmarkUnlinkedMentions
import com.lyrismet.incadent.feature.mention.presentation.cleanedEdit
import com.lyrismet.incadent.feature.phrases.domain.insertPhrase
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val ENTRY_PREVIEW_LENGTH = 60

/** the note composer's draft, the entry being edited and the entry whose action row is open, with what they do */
@Suppress("LongParameterList") // the controller is built from the presenter state once
internal class SessionDraftController(
    private val sessionNoteId: Long,
    private val entryRepository: SessionEntryRepository,
    private val undoController: UndoController,
    val draft: MutableState<TextFieldValue>,
    val editingEntryId: MutableState<Long?>,
    val selectedEntryId: MutableState<Long?>,
    // the note that was just written or returned, it shows fresh ink
    private val onWrite: (Long) -> Unit = {},
) {
    private var sending = false

    /** a cut token goes whole, the caret lands where the same text position now is */
    fun onDraftChange(
        text: String,
        selection: TextRange,
        composition: TextRange? = null,
    ) {
        val counted = typedQuantityEdit(draft.value.text, draft.value.selection.end, text)
        if (counted != null) {
            draft.value = TextFieldValue(counted.text, TextRange(counted.caret))
            return
        }
        draft.value = cleanedEdit(text, selection, composition)
    }

    /** the "@" goes in at the caret, replacing a selection, and the caret lands right after it */
    fun insertMentionTrigger() {
        val current = draft.value
        val inserted = insertMentionTrigger(current.text, current.selection.min, current.selection.max)
        draft.value = TextFieldValue(inserted.text, TextRange(inserted.caret))
    }

    /** the picked mention replaces the "@query" at the caret, the caret lands after it */
    fun pickMention(token: String) {
        val current = draft.value
        val inserted = insertMentionAt(current.text, token, current.selection.end)
        draft.value = TextFieldValue(inserted.text, TextRange(inserted.caret))
    }

    /** the cursor lands after the inserted phrase, same as a picked mention */
    fun insertPhrase(
        phrase: String,
        replacing: String?,
    ) {
        setDraft(insertPhrase(draft.value.text, phrase, replacing))
    }

    /** sends the draft as a new note or as the edit of the open one, an unchanged edit writes nothing */
    fun submit(
        scope: CoroutineScope,
        entries: List<SessionEntry>,
        index: MentionIndex,
    ) {
        // a name typed after "@" without picking it turns into its record's token, or into a "?" tag when there is none
        val body = markUnlinkedMentions(linkTypedMentions(draft.value.text.trim(), index), index)
        val editingId = editingEntryId.value
        // an unchanged save must not flip the "изм." mark, so it only writes when the body actually differs
        val unchanged = editingId != null && entries.find { it.id == editingId }?.body == body
        when {
            body.isEmpty() || sending -> Unit
            unchanged -> cancelEdit()
            else -> write(scope, editingId, body)
        }
    }

    private fun write(
        scope: CoroutineScope,
        editingId: Long?,
        body: String,
    ) {
        sending = true
        val sent = draft.value
        scope.launch {
            try {
                if (editingId != null) {
                    entryRepository.update(editingId, body)
                    onWrite(editingId)
                } else {
                    entryRepository.add(sessionNoteId, body)
                }
                // a failed write throws before this, so the text stays in the composer, and a newer draft is kept
                if (draft.value == sent) cancelEdit()
            } finally {
                sending = false
            }
        }
    }

    fun edit(
        id: Long,
        entries: List<SessionEntry>,
    ) {
        val entry = entries.find { it.id == id } ?: return
        selectedEntryId.value = null
        editingEntryId.value = id
        setDraft(unmarkUnlinkedMentions(entry.body))
    }

    fun cancelEdit() {
        editingEntryId.value = null
        draft.value = TextFieldValue("")
    }

    /** tapping the already selected note deselects it */
    fun toggleSelected(id: Long) {
        selectedEntryId.value = if (selectedEntryId.value == id) null else id
    }

    /** deletes at once and offers undo, drops the edit in progress when the edited entry is the one removed */
    fun delete(
        scope: CoroutineScope,
        id: Long,
        entries: List<SessionEntry>,
        undoTitle: String,
    ) {
        val entry = entries.find { it.id == id } ?: return
        selectedEntryId.value = null
        if (editingEntryId.value == id) cancelEdit()
        scope.launch {
            entryRepository.delete(id)
            val plain = displayMentionText(entry.body)
            val preview = plain.take(ENTRY_PREVIEW_LENGTH)
            val suffix = if (plain.length > ENTRY_PREVIEW_LENGTH) "…" else ""
            undoController.show(undoTitle, "${entry.createdAt.toDisplayTime()} · $preview$suffix") {
                entryRepository.restore(entry)
            }
        }
    }

    /** returns the version before the last edit and offers to take it back, the return is an edit like any other */
    fun revert(
        scope: CoroutineScope,
        entry: SessionEntry,
        undoTitle: String,
    ) {
        if (editingEntryId.value == entry.id) cancelEdit()
        scope.launch {
            entryRepository.revertToPrevious(entry.id)
            onWrite(entry.id)
            undoController.showPlain(undoTitle) {
                entryRepository.revertToPrevious(entry.id)
                onWrite(entry.id)
            }
        }
    }

    private fun setDraft(text: String) {
        draft.value = TextFieldValue(text, TextRange(text.length))
    }
}

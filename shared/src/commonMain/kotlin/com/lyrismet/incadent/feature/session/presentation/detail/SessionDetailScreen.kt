package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.presentation.form.CodexEntryFormEvent
import com.lyrismet.incadent.feature.codex.presentation.form.CodexEntryFormState
import com.lyrismet.incadent.feature.codex.presentation.quickedit.QuickEditState
import com.lyrismet.incadent.feature.codex.presentation.quickedit.QuickEditUiEvent
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySheetEvent
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySummaryItem
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatCardItem
import com.lyrismet.incadent.feature.mention.domain.DeletedMention
import com.lyrismet.incadent.feature.mention.presentation.MentionChipItem
import com.lyrismet.incadent.feature.mention.presentation.MentionCreateSheetState
import com.lyrismet.incadent.feature.mention.presentation.MentionDropdownItem
import com.lyrismet.incadent.feature.phrases.presentation.PhraseSheetEvent
import com.lyrismet.incadent.feature.phrases.presentation.PhraseSheetState
import com.lyrismet.incadent.feature.session.domain.DiffPart
import com.lyrismet.incadent.feature.session.presentation.text.SessionTextEvent
import com.lyrismet.incadent.feature.session.presentation.text.SessionTextSheetState
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

data class SessionDetailState(
    // a finished campaign is read-only, so the note composer stays hidden
    val readOnly: Boolean = false,
    val isLoading: Boolean = true,
    val header: SessionHeaderState = SessionHeaderState(),
    val feed: SessionFeedState = SessionFeedState(),
    // the fight whose delete is waiting for a yes
    val combatDeleteVisible: Boolean = false,
    val draft: String = "",
    val draftSelection: TextRange = TextRange.Zero,
    // the span the keyboard is still composing, kept so a suggestion underline survives the round trip
    val draftComposition: TextRange? = null,
    // the species just inserted that waits for its count to be typed, null otherwise
    val quantityHint: String? = null,
    val mentionSuggestions: List<MentionDropdownItem> = emptyList(),
    val selectedEntity: EntitySummaryItem? = null,
    // a card was tapped and its summary is still being built
    val entityLoading: Boolean = false,
    // the in-place editing of the open entity card
    val quickEdit: QuickEditState = QuickEditState(),
    val editingEntryTimeLabel: String? = null,
    val editingEntryId: Long? = null,
    // pinned and frequent phrases offered in the row above the composer
    val phraseStrip: List<SessionPhraseItem> = emptyList(),
    // phrases continuing the sentence being typed - empty while a mention is being typed or nothing matches
    val phraseCompletions: List<SessionPhraseItem> = emptyList(),
    val phraseSheet: PhraseSheetState? = null,
    val toast: String? = null,
    // the "?" tag sheet of a mention whose record is gone from the codex
    val deletedMentionSheet: DeletedMentionSheetState? = null,
    // the sheet that makes a record out of a typed name
    val mentionCreateSheet: MentionCreateSheetState? = null,
    // the codex form sheet, opened prefilled from the "?" tag sheet
    val entryForm: CodexEntryFormState? = null,
    // the sheet with the version a note had before the last edit
    val lastEdit: LastEditSheetState? = null,
    // someone else saved the note being edited here, the bar over the composer names them
    val remoteEdit: RemoteEditBar? = null,
    // the sheet that sends the session out as a text
    val textSheet: SessionTextSheetState? = null,
    val eventSink: (SessionDetailEvent) -> Unit = {},
) : CircuitUiState {
    val isEditingEntry: Boolean get() = editingEntryTimeLabel != null
}

/** the "Последняя правка" sheet: the note as it is now and as it was, both with the changed words marked */
@Immutable
data class LastEditSheetState(
    val entryId: Long,
    val editorName: String,
    val authorName: String,
    // the time of the note, in the overline of the sheet
    val timeLabel: String,
    val now: List<DiffPart>,
    val was: List<DiffPart>,
    // may return the previous version, anyone who may edit the note
    val canRevert: Boolean,
    // the note is being edited here, the sheet says what saving does instead of offering the old version
    val whileEditing: Boolean = false,
)

/** the bar over the composer while someone else saved the note being edited here */
@Immutable
data class RemoteEditBar(
    val name: String,
    val color: Int,
)

/** what the header draws, apart from the state so a keystroke in the composer leaves it alone */
@Immutable
data class SessionHeaderState(
    val overline: String = "",
    val title: String = "",
    val dateLabel: String = "",
    val isLive: Boolean = true,
    val isTitleEditing: Boolean = false,
    val headerMentions: List<MentionChipItem> = emptyList(),
)

/** what the note list draws, apart from the state so a keystroke in the composer leaves it alone */
@Immutable
data class SessionFeedState(
    val items: List<SessionFeedItem> = emptyList(),
    val readOnly: Boolean = false,
    val selectedEntryId: Long? = null,
    val editingEntryId: Long? = null,
    val highlightedEntryId: Long? = null,
    // the notes another player added or rewrote just now, they unfold or fade into their new text
    val remote: RemoteNotes = RemoteNotes(),
    // the feed of a shared room, its time column is wider to hold the author's name
    val inRoom: Boolean = false,
    // a note edited here, it shows fresh ink too but does not hold the list the way a jump does
    val writtenEntryId: Long? = null,
    // feed position the list scrolls to while the highlight is active - null once the entry is not in the feed yet
    val focusIndex: Int? = null,
)

/** a phrase chip or completion row - [entryCount] is the number of notes a frequent phrase was found in, 0 if pinned */
data class SessionPhraseItem(
    val text: String,
    val label: String,
    val isPinned: Boolean,
    val entryCount: Int,
)

/** one row in the note feed - either a meeting-day separator (multi-day sessions only) or a timestamped note */
sealed interface SessionFeedItem {
    val key: String

    data class DaySeparator(
        override val key: String,
        val label: String,
    ) : SessionFeedItem

    data class Note(
        val entry: SessionEntryItem,
    ) : SessionFeedItem {
        override val key: String get() = "note-${entry.id}"
    }

    /** a fight saved to the session, it sits among the notes by the time it ended */
    data class Combat(
        val card: CombatCardItem,
    ) : SessionFeedItem {
        override val key: String get() = "combat-${card.id}"
    }
}

/** pre-formatted for direct rendering - the Ui never touches a domain model or does formatting itself */
data class SessionEntryItem(
    val id: Long,
    val timeLabel: String,
    val edited: Boolean,
    val segments: List<SessionEntrySegment>,
    // how many codex records the note names without "@" and has not decided on yet - the row under the note shows it
    val autoMatchCount: Int = 0,
    val authorship: EntryAuthorship = EntryAuthorship(),
)

sealed interface SessionEntrySegment {
    data class Text(
        val text: String,
    ) : SessionEntrySegment

    data class Mention(
        val chip: MentionChipItem,
        // which token of its species this is in the note, tells apart two chips of the same species
        val occurrence: Int = 0,
    ) : SessionEntrySegment

    /** a codex name written without "@" - drawn with a dotted underline and linked or left alone on request */
    data class AutoMatch(
        val text: String,
        val entityKey: String,
    ) : SessionEntrySegment
}

sealed interface SessionDetailEvent : CircuitUiEvent {
    data object BackClicked : SessionDetailEvent

    data object TitleEditStarted : SessionDetailEvent

    data object TitleEditFinished : SessionDetailEvent

    data class TitleChanged(
        val title: String,
    ) : SessionDetailEvent

    data class DraftChanged(
        val text: String,
        val selection: TextRange,
        val composition: TextRange? = null,
    ) : SessionDetailEvent

    data object InsertMentionTriggerClicked : SessionDetailEvent

    data class MentionSuggestionPicked(
        val token: String,
    ) : SessionDetailEvent

    /** the "+ Создать «X»…" line of the dropdown */
    data class MentionCreateOpened(
        val name: String,
    ) : SessionDetailEvent

    data class MentionCreateNameChanged(
        val name: String,
    ) : SessionDetailEvent

    data class MentionCreateTypeChanged(
        val type: EntityKind,
    ) : SessionDetailEvent

    data object MentionCreateConfirmed : SessionDetailEvent

    data object MentionCreateDismissed : SessionDetailEvent

    /** a tap or change on the entity card that opens over this screen */
    data class EntitySheet(
        val event: EntitySheetEvent,
    ) : SessionDetailEvent

    /** an in-place edit on the entity card that opens over this screen */
    data class QuickEdit(
        val event: QuickEditUiEvent,
    ) : SessionDetailEvent

    data object SubmitEntryClicked : SessionDetailEvent

    data class EntryClicked(
        val id: Long,
    ) : SessionDetailEvent

    data class EditEntryClicked(
        val id: Long,
    ) : SessionDetailEvent

    /** the "правка: Имя" after a note was tapped */
    data class LastEditClicked(
        val id: Long,
    ) : SessionDetailEvent

    data object LastEditDismissed : SessionDetailEvent

    data object LastEditRevertClicked : SessionDetailEvent

    /** "Показать" on the bar over the composer when someone else saved the note being edited */
    data object RemoteEditShown : SessionDetailEvent

    data object CancelEditEntryClicked : SessionDetailEvent

    data object OutsideTapped : SessionDetailEvent

    data class DeleteEntryClicked(
        val id: Long,
    ) : SessionDetailEvent

    data class CombatDeleteClicked(
        val id: Long,
    ) : SessionDetailEvent

    data object CombatDeleteConfirmed : SessionDetailEvent

    data object CombatDeleteDismissed : SessionDetailEvent

    /** the "Текстом" button of the header */
    data object TextClicked : SessionDetailEvent

    data class Text(
        val event: SessionTextEvent,
    ) : SessionDetailEvent

    data object EndSessionClicked : SessionDetailEvent

    data object ResumeSessionClicked : SessionDetailEvent

    data class PhraseStripPicked(
        val text: String,
    ) : SessionDetailEvent

    data class PhraseCompletionPicked(
        val text: String,
    ) : SessionDetailEvent

    data object PhraseSheetOpened : SessionDetailEvent

    data class PhraseSheet(
        val event: PhraseSheetEvent,
    ) : SessionDetailEvent

    /** a species chip was tapped, its card then shows and changes the count of that very chip */
    data class SpeciesChipClicked(
        val entryId: Long,
        val occurrence: Int,
        val speciesId: Long,
    ) : SessionDetailEvent

    /** a "?" tag was tapped */
    data class DeletedMentionClicked(
        val deleted: DeletedMention,
    ) : SessionDetailEvent

    data object DeletedMentionSheetDismissed : SessionDetailEvent

    data object DeletedMentionCreateClicked : SessionDetailEvent

    /** opens or closes the list of records the tag can be linked to */
    data class DeletedMentionPickingChanged(
        val isPicking: Boolean,
    ) : SessionDetailEvent

    data class DeletedMentionQueryChanged(
        val query: String,
    ) : SessionDetailEvent

    /** [key] is the option id of the picked record */
    data class DeletedMentionLinked(
        val key: String,
    ) : SessionDetailEvent

    data object DeletedMentionKeptAsText : SessionDetailEvent

    /** "Связать" under a note - every auto matched word of it gets its "@" */
    data class AutoMentionsLinkClicked(
        val entryId: Long,
    ) : SessionDetailEvent

    data class AutoMentionsDismissed(
        val entryId: Long,
    ) : SessionDetailEvent

    /** one dotted word was tapped - only that record is linked in the note */
    data class AutoMentionWordClicked(
        val entryId: Long,
        val entityKey: String,
    ) : SessionDetailEvent

    data class EntryForm(
        val event: CodexEntryFormEvent,
    ) : SessionDetailEvent
}

package com.lyrismet.incadent.feature.session.presentation.list

import com.lyrismet.incadent.core.swipehint.SwipeHintTarget
import com.lyrismet.incadent.core.toast.ToastMessage
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomMark
import com.lyrismet.incadent.feature.codex.presentation.quickedit.QuickEditState
import com.lyrismet.incadent.feature.codex.presentation.quickedit.QuickEditUiEvent
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySheetEvent
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySummaryItem
import com.lyrismet.incadent.feature.mention.domain.MentionSegment
import com.lyrismet.incadent.feature.mention.presentation.MentionChipItem
import com.lyrismet.incadent.feature.session.domain.NoteQuery
import com.lyrismet.incadent.feature.session.presentation.list.downtime.DowntimeCard
import com.lyrismet.incadent.feature.session.presentation.list.downtime.DowntimeEvent
import com.lyrismet.incadent.feature.session.presentation.list.downtime.DowntimeSheetState
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

@Serializable
data object SessionListScreen : Screen

data class SessionListState(
    val campaignName: String = "",
    // the mark of a shared campaign, null for a campaign of this device only
    val roomMark: RoomMark? = null,
    // a finished campaign is read-only - no new session, no delete, and the banner offers to resume it
    val campaignArchived: Boolean = false,
    // the read-only copy of a deleted room has its own notice instead of the archive one
    val roomCopy: Boolean = false,
    val campaignId: String? = null,
    val campaignSheet: CampaignSheetState = CampaignSheetState.Hidden,
    val liveSession: LiveSessionItem? = null,
    val sessions: List<SessionListItem> = emptyList(),
    // the sessions have not arrived yet, so the list must not claim there are none
    val isLoading: Boolean = true,
    val selectedEntity: EntitySummaryItem? = null,
    // a card was tapped and its summary is still being built
    val entityLoading: Boolean = false,
    // the in-place editing of the open entity card
    val quickEdit: QuickEditState = QuickEditState(),
    // what the party did between two sessions, each card sits above the session it follows
    val downtimes: List<DowntimeCard> = emptyList(),
    // the edit mode: sessions can be moved, a past one added and a downtime put between any two
    val editing: Boolean = false,
    // the label of each place of the diary by date, the oldest first - what a session is called once it is moved there
    val positionLabels: List<String> = emptyList(),
    val downtimeSheet: DowntimeSheetState = DowntimeSheetState.Hidden,
    val noteSearch: NoteSearchState = NoteSearchState(),
    val toast: ToastMessage? = null,
    // the archive row the one-time swipe-to-delete hint peeks on - always delete-only, sessions have no swipe-edit
    val swipeHintTarget: SwipeHintTarget<Long>? = null,
    val eventSink: (SessionListEvent) -> Unit = {},
) : CircuitUiState {
    val hasSessions: Boolean get() = liveSession != null || sessions.isNotEmpty()
}

/** the notes search over the list, the field shows once there is more than one session and not in the edit mode */
data class NoteSearchState(
    val available: Boolean = false,
    val query: String = "",
    // null while nothing is searched, then the list shows the sessions
    val results: NoteSearchResults? = null,
    // the notes to search have not arrived yet
    val isLoading: Boolean = false,
) {
    val active: Boolean get() = query.isNotBlank()
}

data class NoteSearchResults(
    // the query these are the answer to, the field may already hold a newer one
    val query: String,
    val words: NoteQuery,
    val days: List<FoundDayItem>,
) {
    val noteCount: Int get() = days.sumOf { it.notes.size }
}

/** the found notes of one day of a session under one heading */
data class FoundDayItem(
    val sessionId: Long,
    val numberLabel: String,
    val title: String,
    val day: Int,
    val notes: List<FoundNoteItem>,
)

data class FoundNoteItem(
    val entryId: Long,
    val timeLabel: String,
    val segments: List<MentionSegment>,
)

/** pre-formatted for direct rendering - the Ui never touches a domain model or does formatting itself */
data class SessionListItem(
    val id: Long,
    val numberLabel: String,
    val arabicNumber: Int,
    val title: String,
    val dateLabel: String,
    // the archive row's meta line is the date and this count, the live card shows its own notes summary
    val noteCount: Int,
    // distinct @-mentioned entities (any type) across every note of the session, 0 hides the "@ N" badge
    val mentionCount: Int = 0,
    // added in the edit mode and not moved to its place yet
    val isNew: Boolean = false,
)

/** the "currently running" session card shown above the archive - tapping it resumes note-taking */
data class LiveSessionItem(
    val id: Long,
    val numberLabel: String,
    val overline: String,
    val title: String,
    val dateLabel: String,
    val notesSummary: String,
    val mentions: List<MentionChipItem>,
)

sealed interface SessionOrderEvent {
    /** "Edit" or "Done" over the list */
    data object EditToggled : SessionOrderEvent

    data object PastSessionAdded : SessionOrderEvent

    /** a session was dropped on place [toIndex] of the past sessions as listed, the newest being 0 */
    data class SessionMoved(
        val id: Long,
        val toIndex: Int,
    ) : SessionOrderEvent
}

sealed interface SessionListEvent : CircuitUiEvent {
    data object NewSessionClicked : SessionListEvent

    /** a press of the edit mode of the list */
    data class Order(
        val event: SessionOrderEvent,
    ) : SessionListEvent

    data class SearchQueryChanged(
        val query: String,
    ) : SessionListEvent

    /** a note the search found was tapped */
    data class FoundNoteClicked(
        val sessionId: Long,
        val entryId: Long,
    ) : SessionListEvent

    data class SessionClicked(
        val id: Long,
    ) : SessionListEvent

    data class DeleteSessionClicked(
        val id: Long,
    ) : SessionListEvent

    /** a tap or change on the entity card that opens over this screen */
    data class EntitySheet(
        val event: EntitySheetEvent,
    ) : SessionListEvent

    /** an in-place edit on the entity card that opens over this screen */
    data class QuickEdit(
        val event: QuickEditUiEvent,
    ) : SessionListEvent

    /** a press on a downtime card, its window or its editor */
    data class Downtime(
        val event: DowntimeEvent,
    ) : SessionListEvent

    data class CampaignSheet(
        val event: CampaignSheetEvent,
    ) : SessionListEvent
}

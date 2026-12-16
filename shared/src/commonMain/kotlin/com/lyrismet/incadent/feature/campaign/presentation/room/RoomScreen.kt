package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** the "Комната" sheet of a shared campaign, drawn over whatever screen opened it, [leaving] opens the leave dialog */
@Serializable
data class RoomScreen(
    val campaignId: String,
    val leaving: Boolean = false,
) : Screen

/** what stands in place of the invite code, shown to the owner only */
sealed interface InviteView {
    data class Code(
        val code: String,
        val daysLeft: Int,
    ) : InviteView

    data class Expired(
        val code: String,
    ) : InviteView

    data object Full : InviteView
}

/** one line of the member list, [character] is null while there is nothing to show */
data class RoomMemberRow(
    val uid: String,
    val name: String,
    val color: Int,
    val character: String? = null,
    val hidden: Boolean = false,
    val isMe: Boolean = false,
    val isOwner: Boolean = false,
    val left: Boolean = false,
)

data class MyRoomSettings(
    val showCharacter: Boolean,
    val allowEdits: Boolean,
    val signByCharacter: Boolean,
    val playerName: String,
    val characterName: String?,
)

data class RoomView(
    val isOwner: Boolean,
    val memberCount: Int,
    val invite: InviteView?,
    val members: List<RoomMemberRow>,
    val settings: MyRoomSettings?,
)

/** the confirmation over the sheet */
sealed interface RoomDialog {
    data class ResetCode(
        val code: String,
    ) : RoomDialog

    data class Delete(
        val typed: String = "",
    ) : RoomDialog {
        fun matches(campaignName: String): Boolean = typed.trim() == campaignName.trim()
    }

    data object Leave : RoomDialog

    data class Exclude(
        val member: RoomMemberRow,
    ) : RoomDialog
}

data class RoomState(
    val campaignName: String = "",
    // null until the server or its cache has said anything
    val room: RoomView? = null,
    val menuFor: String? = null,
    val dialog: RoomDialog? = null,
    val busy: Boolean = false,
    // why the last change did not happen, never [RoomActionResult.DONE]
    val error: RoomActionResult? = null,
    // null while this campaign is not being synced
    val sync: SyncStatus? = null,
    // the name of this account's character, the leave dialog offers to save it first
    val myCharacter: String? = null,
    val eventSink: (RoomSheetEvent) -> Unit = {},
) : CircuitUiState {
    val canDelete: Boolean
        get() = (dialog as? RoomDialog.Delete)?.matches(campaignName) == true
}

sealed interface RoomSheetEvent : CircuitUiEvent {
    data object Closed : RoomSheetEvent

    data class MenuOpened(
        val uid: String,
    ) : RoomSheetEvent

    data object MenuClosed : RoomSheetEvent

    data class ExcludeClicked(
        val uid: String,
    ) : RoomSheetEvent

    data object ResetClicked : RoomSheetEvent

    /** the expired code is replaced at once, there is nothing left to lose */
    data object NewCodeClicked : RoomSheetEvent

    data object DeleteClicked : RoomSheetEvent

    data object LeaveClicked : RoomSheetEvent

    /** the leave dialog's "Экспорт в файл", the character file before the room goes */
    data object LeaveExportClicked : RoomSheetEvent

    data class TypedChanged(
        val value: String,
    ) : RoomSheetEvent

    data object RetryClicked : RoomSheetEvent

    data object Confirmed : RoomSheetEvent

    data object DialogDismissed : RoomSheetEvent

    data class SettingChanged(
        val setting: RoomSetting,
        val on: Boolean,
    ) : RoomSheetEvent
}

package com.lyrismet.incadent.feature.campaign.presentation.room

import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** tells that the room of the open campaign is gone, drawn over the app and empty until then */
@Serializable
data object RoomLostScreen : Screen

/** this account's party record in the lost room, the one a file can save */
data class LostCharacter(
    val memberId: Long,
    val name: String,
)

/** why the room is gone, each has its own sheet */
sealed interface LostRoom {
    val campaignName: String

    /** the server turned this account away, the campaign leaves the phone once the sheet closes */
    data class Excluded(
        override val campaignName: String,
        val character: LostCharacter?,
    ) : LostRoom

    /** the owner deleted the room, its copy stays read-only for [daysLeft] days */
    data class Deleted(
        override val campaignName: String,
        val daysLeft: Int,
    ) : LostRoom
}

data class RoomLostState(
    // null while there is nothing to tell
    val lost: LostRoom? = null,
    val confirmingClose: Boolean = false,
    val eventSink: (RoomLostEvent) -> Unit = {},
) : CircuitUiState

sealed interface RoomLostEvent : CircuitUiEvent {
    data object SaveCharacterClicked : RoomLostEvent

    data object CloseClicked : RoomLostEvent

    data object CloseConfirmed : RoomLostEvent

    data object CloseCancelled : RoomLostEvent

    data object KeepClicked : RoomLostEvent

    data object ExportCampaignClicked : RoomLostEvent

    data object LaterClicked : RoomLostEvent
}

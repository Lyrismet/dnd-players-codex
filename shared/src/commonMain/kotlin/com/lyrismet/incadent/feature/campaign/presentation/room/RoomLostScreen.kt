package com.lyrismet.incadent.feature.campaign.presentation.room

import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** tells that the room of the open campaign is gone, drawn over the app and empty until then */
@Serializable
data object RoomLostScreen : Screen

data class RoomLostState(
    // null while there is nothing to tell
    val campaignName: String? = null,
    val confirmingDelete: Boolean = false,
    val eventSink: (RoomLostEvent) -> Unit = {},
) : CircuitUiState

sealed interface RoomLostEvent : CircuitUiEvent {
    data object KeepClicked : RoomLostEvent

    data object DeleteClicked : RoomLostEvent

    data object DeleteConfirmed : RoomLostEvent

    data object DeleteCancelled : RoomLostEvent
}

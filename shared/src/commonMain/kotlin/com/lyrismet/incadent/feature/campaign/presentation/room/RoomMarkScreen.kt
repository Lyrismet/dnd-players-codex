package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomMark
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** the room mark on its own, for a header whose screen knows nothing of rooms - the fight */
@Serializable
data object RoomMarkScreen : Screen

data class RoomMarkState(
    // null while the open campaign is not a room
    val mark: RoomMark? = null,
    val eventSink: (RoomMarkEvent) -> Unit = {},
) : CircuitUiState

sealed interface RoomMarkEvent : CircuitUiEvent {
    data object Clicked : RoomMarkEvent
}

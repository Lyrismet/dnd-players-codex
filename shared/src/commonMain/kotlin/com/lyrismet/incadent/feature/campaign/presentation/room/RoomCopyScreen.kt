package com.lyrismet.incadent.feature.campaign.presentation.room

import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** the notice over every tab of the read-only copy of a deleted room, empty for any other campaign */
@Serializable
data object RoomCopyScreen : Screen

data class RoomCopyState(
    // null hides the notice
    val daysLeft: Int? = null,
    val eventSink: (RoomCopyEvent) -> Unit = {},
) : CircuitUiState

sealed interface RoomCopyEvent : CircuitUiEvent {
    data object ExportClicked : RoomCopyEvent
}

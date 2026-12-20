package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.feature.campaign.domain.model.FileCharacter
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** the sheet of a member back in a room, their old party record [characterKey] found by account */
@Serializable
data class RoomReturnScreen(
    val campaignId: String,
    val campaignName: String,
    val characterKey: String,
    val playerName: String,
) : Screen

/** where the return sheet is - a file to load, no file, a file picked or a new character */
sealed interface ReturnStep {
    data object Start : ReturnStep

    data object NoFile : ReturnStep

    /** [hero] is null while the file is read or when it holds none */
    data class Picked(
        val fileName: String,
        val hero: FileCharacter? = null,
    ) : ReturnStep

    data class NewCharacter(
        val form: CharacterForm,
    ) : ReturnStep
}

data class RoomReturnState(
    val campaignName: String,
    val card: RoomMemberRow,
    val step: ReturnStep = ReturnStep.Start,
    // the old record has not come in yet, so it cannot be taken
    val waiting: Boolean = true,
    val busy: Boolean = false,
    val failed: Boolean = false,
    val eventSink: (RoomReturnEvent) -> Unit = {},
) : CircuitUiState {
    val canAttach: Boolean get() = !waiting && !busy && (step as? ReturnStep.Picked)?.hero != null
}

sealed interface RoomReturnEvent : CircuitUiEvent {
    data class FilePicked(
        val origin: FileOrigin,
    ) : RoomReturnEvent

    data object NoFileClicked : RoomReturnEvent

    data object AttachClicked : RoomReturnEvent

    data object BareClicked : RoomReturnEvent

    data object NewClicked : RoomReturnEvent

    data class FormChanged(
        val form: CharacterForm,
    ) : RoomReturnEvent

    data object NewSaved : RoomReturnEvent

    data object Closed : RoomReturnEvent
}

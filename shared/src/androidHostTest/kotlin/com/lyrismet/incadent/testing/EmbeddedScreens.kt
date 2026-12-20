package com.lyrismet.incadent.testing

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomCopyScreen
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomCopyState
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.runtime.presenter.Presenter

// a tab embeds the notice of a deleted room copy, a screenshot of an ordinary campaign draws it empty
private val quiet = Circuit.Builder().quietRoomCopy().build()

/** gives a tab under a screenshot test the screens it embeds */
@Composable
fun WithEmbeddedScreens(
    circuit: Circuit = quiet,
    content: @Composable () -> Unit,
) = CircuitCompositionLocals(circuit, content = content)

/** adds the empty room copy notice to a test circuit */
fun Circuit.Builder.quietRoomCopy(): Circuit.Builder =
    addPresenter<RoomCopyScreen, RoomCopyState> { _, _, _ ->
        object : Presenter<RoomCopyState> {
            @Composable
            override fun present() = RoomCopyState()
        }
    }.addUi<RoomCopyScreen, RoomCopyState> { _, _ -> }

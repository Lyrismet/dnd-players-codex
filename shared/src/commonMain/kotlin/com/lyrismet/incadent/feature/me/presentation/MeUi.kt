package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppLoader
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomCopyScreen
import com.slack.circuit.foundation.CircuitContent

/** draws the screen of the player's own character, nothing else */
@Composable
fun MeUi(
    state: MeState,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(AppPalette.Background).statusBarsPadding()) {
        CircuitContent(RoomCopyScreen, modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp))
        Box(modifier = Modifier.weight(1f)) {
            when (val content = state.content) {
                MeContent.Loading -> AppLoader(Modifier.align(Alignment.Center))
                is MeContent.Pick -> MePickUi(content, state.eventSink)
                is MeContent.Character -> MeCharacterUi(content.character, state.eventSink)
            }
        }
    }
}

package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lyrismet.incadent.feature.campaign.presentation.sheet.RoomPill

/** the room mark, nothing for a campaign of this device only */
@Composable
fun RoomMarkUi(
    state: RoomMarkState,
    modifier: Modifier = Modifier,
) {
    state.mark?.let { RoomPill(it, { state.eventSink(RoomMarkEvent.Clicked) }, modifier) }
}

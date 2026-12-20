package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.sheet.markClicked
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberRoomMark
import com.slack.circuit.runtime.presenter.Presenter

/** watches the room of the open campaign and opens its sheet */
class RoomMarkPresenter(
    private val campaigns: CampaignRepository,
    private val room: RoomServices,
) : Presenter<RoomMarkState> {
    @Composable
    override fun present(): RoomMarkState {
        val current by remember { campaigns.observeCurrent() }.collectAsState(initial = null)
        val overlay = LocalOverlayNavigator.current
        return RoomMarkState(rememberRoomMark(current, room)) { event ->
            when (event) {
                RoomMarkEvent.Clicked -> room.markClicked(current, overlay)
            }
        }
    }
}

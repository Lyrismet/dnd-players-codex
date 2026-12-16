package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.copyDaysLeft
import com.lyrismet.incadent.feature.campaign.domain.model.isRoomCopy
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ExportScreen
import com.slack.circuit.runtime.presenter.Presenter
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** counts the days the copy of a deleted room has left and opens its export */
class RoomCopyPresenter(
    private val campaigns: CampaignRepository,
) : Presenter<RoomCopyState> {
    @OptIn(ExperimentalTime::class)
    @Composable
    override fun present(): RoomCopyState {
        val current by remember { campaigns.observeCurrent() }.collectAsState(initial = null)
        val overlay = LocalOverlayNavigator.current
        // until the gone sheet is answered the copy is still live and that sheet speaks for it
        val copy = current?.takeIf { it.status == CampaignStatus.ARCHIVED && it.isRoomCopy }?.room
        return RoomCopyState(copy?.copyDaysLeft(Clock.System.now().toEpochMilliseconds())) { event ->
            when (event) {
                RoomCopyEvent.ExportClicked -> current?.let { overlay.goTo(ExportScreen(it.id)) }
            }
        }
    }
}

package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.slack.circuit.runtime.presenter.Presenter

/** watches for the open campaign losing its room, told once until the app or the campaign is reopened */
class RoomLostPresenter(
    private val campaigns: CampaignRepository,
    private val sync: SyncRepository,
) : Presenter<RoomLostState> {
    @Composable
    override fun present(): RoomLostState {
        val current by remember { campaigns.observeCurrent() }.collectAsState(initial = null)
        val synced by remember { sync.observeStatus() }.collectAsState(initial = null)
        var closed by rememberSaveable { mutableStateOf<String?>(null) }

        val lost =
            current?.takeIf {
                it.id == synced?.campaignId && synced?.status == SyncStatus.Unavailable && it.id != closed
            }
        return RoomLostState(lost?.name) { event ->
            when (event) {
                RoomLostEvent.Closed -> closed = lost?.id
            }
        }
    }
}

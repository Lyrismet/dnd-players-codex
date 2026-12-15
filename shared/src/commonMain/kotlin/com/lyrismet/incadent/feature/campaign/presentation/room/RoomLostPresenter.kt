package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.launch

/** asks what becomes of the open campaign once its room is gone, kept as a local one or removed from the phone */
class RoomLostPresenter(
    private val campaigns: CampaignRepository,
    private val rooms: RoomRepository,
    private val sync: SyncRepository,
) : Presenter<RoomLostState> {
    @Composable
    override fun present(): RoomLostState {
        val current by remember { campaigns.observeCurrent() }.collectAsState(initial = null)
        val synced by remember { sync.observeStatus() }.collectAsState()
        var confirming by rememberSaveable { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        val lost = current?.takeIf { it.id == synced?.campaignId && synced?.status == SyncStatus.Unavailable }
        return RoomLostState(lost?.name, confirming && lost != null) { event ->
            val id = lost?.id ?: return@RoomLostState
            when (event) {
                RoomLostEvent.KeepClicked -> scope.launch { rooms.keepAsLocal(id) }
                RoomLostEvent.DeleteClicked -> confirming = true
                RoomLostEvent.DeleteCancelled -> confirming = false
                RoomLostEvent.DeleteConfirmed -> {
                    confirming = false
                    scope.launch { campaigns.deleteWithData(id) }
                }
            }
        }
    }
}

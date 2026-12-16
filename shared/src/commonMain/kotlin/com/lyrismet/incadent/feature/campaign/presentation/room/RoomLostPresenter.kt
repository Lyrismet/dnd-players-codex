package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.domain.model.copyDaysLeft
import com.lyrismet.incadent.feature.campaign.domain.model.isRoomCopy
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ExportScreen
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import com.slack.circuit.runtime.GoToNavigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** asks what becomes of the open campaign once its room is gone, the character or the campaign saved first */
class RoomLostPresenter(
    private val campaigns: CampaignRepository,
    private val rooms: RoomRepository,
    private val sync: SyncRepository,
    private val party: PartyRepository,
) : Presenter<RoomLostState> {
    @Composable
    override fun present(): RoomLostState {
        val current by remember { campaigns.observeCurrent() }.collectAsState(initial = null)
        val synced by remember { sync.observeStatus() }.collectAsState()
        // only the player character matters, so other party edits do not recompose this app-wide sheet
        val mine by remember {
            party
                .observeAll()
                .map { all -> all.firstOrNull { it.isPlayerCharacter }?.let { LostCharacter(it.id, it.name) } }
                .distinctUntilChanged()
        }.collectAsState(initial = null)
        var confirming by rememberSaveable { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val overlay = LocalOverlayNavigator.current

        val campaign = current
        val lost = campaign?.let { lostOf(it, synced, mine) }
        return RoomLostState(lost, confirming && lost is LostRoom.Excluded) { event ->
            val id = campaign?.id ?: return@RoomLostState
            when (event) {
                RoomLostEvent.CloseClicked -> confirming = true
                RoomLostEvent.CloseCancelled -> confirming = false
                RoomLostEvent.CloseConfirmed -> {
                    confirming = false
                    scope.launch { campaigns.deleteWithData(id) }
                }
                else -> answer(event, id, lost, scope, overlay)
            }
        }
    }

    private fun answer(
        event: RoomLostEvent,
        id: String,
        lost: LostRoom?,
        scope: CoroutineScope,
        overlay: GoToNavigator,
    ) {
        when (event) {
            RoomLostEvent.SaveCharacterClicked ->
                (lost as? LostRoom.Excluded)?.character?.let { overlay.goTo(ExportScreen(id, it.memberId)) }
            RoomLostEvent.KeepClicked -> scope.launch { rooms.keepAsLocal(id) }
            RoomLostEvent.ExportCampaignClicked -> {
                scope.launch { rooms.keepCopy(id) }
                overlay.goTo(ExportScreen(id))
            }
            RoomLostEvent.LaterClicked -> scope.launch { rooms.keepCopy(id) }
            else -> Unit
        }
    }

    private fun lostOf(
        campaign: Campaign,
        synced: RoomSync?,
        mine: LostCharacter?,
    ): LostRoom? =
        when {
            campaign.isRoomCopy ->
                LostRoom.Deleted(campaign.name, daysLeft(campaign)).takeIf { campaign.status == CampaignStatus.LIVE }
            campaign.id == synced?.campaignId && synced.status == SyncStatus.Unavailable ->
                LostRoom.Excluded(campaign.name, mine)
            else -> null
        }

    @OptIn(ExperimentalTime::class)
    private fun daysLeft(campaign: Campaign): Int =
        campaign.room?.copyDaysLeft(Clock.System.now().toEpochMilliseconds()) ?: 0
}

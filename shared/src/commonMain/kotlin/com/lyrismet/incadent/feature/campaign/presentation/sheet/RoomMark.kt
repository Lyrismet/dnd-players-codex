package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomScreen
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomServices
import com.slack.circuit.runtime.GoToNavigator
import kotlinx.coroutines.flow.onEach

/** what the mark of a shared campaign shows, [sync] is null while its room is not being synced */
data class RoomMark(
    val members: Int,
    val sync: SyncStatus? = null,
    // an own campaign kept on the account's devices, the mark shows the sync alone and opens no room
    val personal: Boolean = false,
)

/** the mark of the open campaign, null while it is not a room - the sheets pass the counts they already watch */
@Composable
fun rememberRoomMark(
    current: Campaign?,
    room: RoomServices,
    memberCounts: Map<String, Int>? = rememberMemberCounts(room),
): RoomMark? {
    val sync by remember { room.sync.observeStatus() }.collectAsState()
    val status = sync?.takeIf { it.campaignId == current?.id }?.status
    return if (current != null && current.room == null) {
        status?.let { RoomMark(0, it, personal = true) }
    } else {
        // no mark until the counts are read, a mark saying 0 would change a moment later
        memberCounts?.let { current?.roomMembers(it) }?.let { RoomMark(it, status) }
    }
}

/** a tap on the mark - the room sheet of a room, a new try for an own campaign whose sync failed */
fun RoomServices.markClicked(
    campaign: Campaign?,
    overlay: GoToNavigator,
) {
    when {
        campaign == null -> Unit
        campaign.room != null -> overlay.goTo(RoomScreen(campaign.id))
        sync.observeStatus().value?.status is SyncStatus.Failed -> sync.retry()
    }
}

/** null until the first read of this run of the app */
@Composable
internal fun rememberMemberCounts(room: RoomServices): Map<String, Int>? {
    val counts by remember { room.rooms.observeMemberCounts().onEach { room.lastMemberCounts = it } }
        .collectAsState(initial = room.lastMemberCounts)
    return counts
}

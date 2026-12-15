package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomServices
import kotlinx.coroutines.flow.onEach

/** what the mark of a shared campaign shows, [sync] is null while its room is not being synced */
data class RoomMark(
    val members: Int,
    val sync: SyncStatus? = null,
)

/** the mark of the open campaign, null while it is not a room - the sheets pass the counts they already watch */
@Composable
fun rememberRoomMark(
    current: Campaign?,
    room: RoomServices,
    memberCounts: Map<String, Int>? = rememberMemberCounts(room),
): RoomMark? {
    val sync by remember { room.sync.observeStatus() }.collectAsState()
    // no mark until the counts are read, a mark saying 0 would change a moment later
    val members = memberCounts?.let { current?.roomMembers(it) } ?: return null
    return RoomMark(members, sync?.takeIf { it.campaignId == current?.id }?.status)
}

/** null until the first read of this run of the app */
@Composable
internal fun rememberMemberCounts(room: RoomServices): Map<String, Int>? {
    val counts by remember { room.rooms.observeMemberCounts().onEach { room.lastMemberCounts = it } }
        .collectAsState(initial = room.lastMemberCounts)
    return counts
}

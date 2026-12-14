package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomServices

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
    memberCounts: Map<String, Int> = rememberMemberCounts(room),
): RoomMark? {
    val sync by remember { room.sync.observeStatus() }.collectAsState(initial = null)
    val members = current?.roomMembers(memberCounts) ?: return null
    return RoomMark(members, sync?.takeIf { it.campaignId == current.id }?.status)
}

@Composable
private fun rememberMemberCounts(room: RoomServices): Map<String, Int> {
    val counts by remember { room.rooms.observeMemberCounts() }.collectAsState(initial = emptyMap())
    return counts
}

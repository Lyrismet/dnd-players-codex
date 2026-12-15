package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.lyrismet.incadent.feature.campaign.domain.RoomPeople
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import kotlinx.coroutines.flow.flowOf

/** who is who in the open campaign's room, null in a campaign of this device */
val LocalRoomPeople = staticCompositionLocalOf<RoomPeople?> { null }

/** the people of the open campaign's room, read once at the root so every sheet that names an editor shares it */
@Composable
fun rememberRoomPeople(
    campaigns: CampaignRepository,
    rooms: RoomRepository,
): RoomPeople? {
    val campaign by campaigns.observeCurrent().collectAsState(initial = null)
    val roomId = campaign?.takeIf { it.room != null }?.id
    val room by remember(roomId) { roomId?.let(rooms::observeRoom) ?: flowOf(null) }.collectAsState(initial = null)
    return remember(room) { room?.let { RoomPeople(it.members) } }
}

package com.lyrismet.incadent.feature.campaign.domain.repository

import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import kotlinx.coroutines.flow.StateFlow

/** keeps a shared campaign and its remote copy in step, the database stays the only thing screens read */
interface SyncRepository {
    /** syncs [campaignId] with room [roomId] until the caller is cancelled, nothing happens while signed out */
    suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    )

    /** where the room being synced stands, null while none is */
    fun observeStatus(): StateFlow<RoomSync?>

    /** starts the running sync over, what the server refused goes out again */
    fun retry()
}

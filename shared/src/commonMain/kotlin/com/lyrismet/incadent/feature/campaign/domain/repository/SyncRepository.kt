package com.lyrismet.incadent.feature.campaign.domain.repository

import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** keeps a shared campaign and its remote copy in step, the database stays the only thing screens read */
interface SyncRepository {
    /** syncs [campaignId] with room [roomId] until the caller is cancelled, nothing happens while signed out */
    suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    )

    /**
     * keeps the account's own campaigns outside rooms on all its devices while signed in with the sync right, the open
     * one record by record, until the caller is cancelled
     */
    suspend fun syncPersonal()

    /** how many changes of this device the server has not taken yet, rooms and personal data together */
    fun observeUnsent(): Flow<Int>

    /** where the campaign being synced stands, a room or an own campaign, null while none is */
    fun observeStatus(): StateFlow<RoomSync?>

    /** starts the running sync over, what the server refused goes out again */
    fun retry()
}

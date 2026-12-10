package com.lyrismet.incadent.feature.campaign.domain.repository

/** keeps a shared campaign and its remote copy in step, the database stays the only thing screens read */
interface SyncRepository {
    /** syncs [campaignId] with room [roomId] until the caller is cancelled, nothing happens while signed out */
    suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    )
}

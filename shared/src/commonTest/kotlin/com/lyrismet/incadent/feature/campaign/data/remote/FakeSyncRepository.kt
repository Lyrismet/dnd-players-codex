package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.RoomSync
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** reports the status the test set and counts the retries, nothing is synced */
class FakeSyncRepository : SyncRepository {
    val status = MutableStateFlow<RoomSync?>(null)
    val unsent = MutableStateFlow(0)
    var retries = 0

    override suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    ) = Unit

    override suspend fun syncPersonal() = Unit

    override fun observeUnsent(): Flow<Int> = unsent

    override fun observeStatus(): StateFlow<RoomSync?> = status

    override fun retry() {
        retries++
    }
}

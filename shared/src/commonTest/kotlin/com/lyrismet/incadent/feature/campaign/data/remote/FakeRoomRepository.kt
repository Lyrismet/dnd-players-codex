package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** answers create and join with what the test set, and remembers what was asked */
class FakeRoomRepository : RoomRepository {
    var createResult: CreateRoomResult = CreateRoomResult.Failed
    var joinResult: JoinRoomResult = JoinRoomResult.NotFound
    var pendingJoin: CompletableDeferred<JoinRoomResult>? = null
    val counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val created = mutableListOf<Pair<String, String?>>()
    val joined = mutableListOf<String>()
    val shown = mutableListOf<Pair<String, Boolean>>()
    val characters = mutableListOf<Pair<String, MyCharacter>>()

    override suspend fun create(
        name: String,
        sourceCampaignId: String?,
    ): CreateRoomResult {
        created += name to sourceCampaignId
        return createResult
    }

    override suspend fun join(code: String): JoinRoomResult {
        joined += code
        return pendingJoin?.await() ?: joinResult
    }

    override fun observeMemberCounts(): Flow<Map<String, Int>> = counts

    override suspend fun setShowCharacter(
        campaignId: String,
        show: Boolean,
    ) {
        shown += campaignId to show
    }

    override suspend fun addMyCharacter(
        campaignId: String,
        character: MyCharacter,
    ) {
        characters += campaignId to character
    }

    override suspend fun syncOpenRoom() = Unit
}

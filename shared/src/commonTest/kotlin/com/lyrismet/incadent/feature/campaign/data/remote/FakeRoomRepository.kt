package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomDetails
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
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

    val room = MutableStateFlow<RoomDetails?>(null)
    val settings = mutableListOf<Pair<RoomSetting, Boolean>>()
    val actions = mutableListOf<String>()
    var actionResult = RoomActionResult.DONE

    override fun observeRoom(campaignId: String): Flow<RoomDetails?> = room

    override suspend fun setSetting(
        campaignId: String,
        setting: RoomSetting,
        on: Boolean,
    ) {
        settings += setting to on
    }

    override suspend fun resetCode(campaignId: String) = action("reset")

    override suspend fun exclude(
        campaignId: String,
        uid: String,
    ) = action("exclude $uid")

    override suspend fun leave(campaignId: String) = action("leave")

    override suspend fun delete(campaignId: String) = action("delete")

    override suspend fun keepAsLocal(campaignId: String) {
        actions += "keep $campaignId"
    }

    override suspend fun keepCopy(campaignId: String) {
        actions += "copy $campaignId"
    }

    override suspend fun reclaimCharacter(
        campaignId: String,
        memberId: Long,
    ) {
        actions += "reclaim $memberId"
    }

    private fun action(name: String): RoomActionResult {
        actions += name
        return actionResult
    }

    override suspend fun addMyCharacter(
        campaignId: String,
        character: MyCharacter,
    ) {
        characters += campaignId to character
    }

    override suspend fun syncOpenRoom() = Unit
}

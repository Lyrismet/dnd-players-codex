package com.lyrismet.incadent.feature.campaign.domain.repository

import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import kotlinx.coroutines.flow.Flow

/** the rooms of the signed-in account - each one is a campaign of this device shared through the server */
interface RoomRepository {
    /** a new room named [name], empty or a copy of [sourceCampaignId] with keys of its own, the source stays */
    suspend fun create(
        name: String,
        sourceCampaignId: String? = null,
    ): CreateRoomResult

    /** joins the room of [code], the campaign appears in the library and fills up once it is open */
    suspend fun join(code: String): JoinRoomResult

    /** the member count of every room campaign by campaign id, a room not heard from yet is left out */
    fun observeMemberCounts(): Flow<Map<String, Int>>

    /** whether the party sees this account's character card in the room of [campaignId] */
    suspend fun setShowCharacter(
        campaignId: String,
        show: Boolean,
    )

    /** adds the player character of this account to [campaignId], the "я" of the party */
    suspend fun addMyCharacter(
        campaignId: String,
        character: MyCharacter,
    )

    /** keeps the open room campaign in step with its room while the caller runs, nothing for a local campaign */
    suspend fun syncOpenRoom()
}

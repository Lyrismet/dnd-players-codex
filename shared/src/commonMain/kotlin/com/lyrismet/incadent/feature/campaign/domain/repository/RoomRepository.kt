package com.lyrismet.incadent.feature.campaign.domain.repository

import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomDetails
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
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

    /** the room of [campaignId], null for a campaign of this device only or while nothing is known of the room */
    fun observeRoom(campaignId: String): Flow<RoomDetails?>

    /** one of this account's own switches in the room of [campaignId] */
    suspend fun setSetting(
        campaignId: String,
        setting: RoomSetting,
        on: Boolean,
    )

    /** a new code for the room of [campaignId], the old one stops working */
    suspend fun resetCode(campaignId: String): RoomActionResult

    /** the owner takes [uid] out and the code changes, their notes and character record stay in the room */
    suspend fun exclude(
        campaignId: String,
        uid: String,
    ): RoomActionResult

    /** this account leaves the room, the local campaign is the caller's to remove */
    suspend fun leave(campaignId: String): RoomActionResult

    /** the owner removes the room with everything in it, their campaign stays on the device as a local one */
    suspend fun delete(campaignId: String): RoomActionResult

    /** turns a campaign whose room is gone into one of this device only, nothing about the room is kept */
    suspend fun keepAsLocal(campaignId: String)

    /** the copy of a deleted room turns read-only until it runs out, it stays the open campaign */
    suspend fun keepCopy(campaignId: String)

    /** a member back in the room takes their old party record [memberId] as their "я" again */
    suspend fun reclaimCharacter(
        campaignId: String,
        memberId: Long,
    )

    /** adds the player character of this account to [campaignId], the "я" of the party */
    suspend fun addMyCharacter(
        campaignId: String,
        character: MyCharacter,
    )

    /**
     * keeps the open room campaign in step with its room while the caller runs, nothing for a local campaign.
     * Copies of deleted rooms that ran out leave the phone first
     */
    suspend fun syncOpenRoom()
}

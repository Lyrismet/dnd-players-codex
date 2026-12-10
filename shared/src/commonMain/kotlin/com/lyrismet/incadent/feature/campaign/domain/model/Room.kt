package com.lyrismet.incadent.feature.campaign.domain.model

/** the room a campaign is shared through, [isOwner] when this account created it */
data class CampaignRoom(
    val roomId: String,
    val isOwner: Boolean,
)

/** the code a room is joined with, [expiresAt] in epoch milliseconds */
data class RoomInvite(
    val code: String,
    val expiresAt: Long,
)

/** how creating a room ended - the local campaign exists only after [Created] */
sealed interface CreateRoomResult {
    data class Created(
        val campaignId: String,
        val name: String,
        val invite: RoomInvite,
    ) : CreateRoomResult

    data object Offline : CreateRoomResult

    data object Failed : CreateRoomResult
}

/** how joining by code ended - a code that is unknown or too old reads the same, a new one is needed either way */
sealed interface JoinRoomResult {
    /** [others] are the names of the members besides this account */
    data class Joined(
        val campaignId: String,
        val name: String,
        val others: List<String>,
    ) : JoinRoomResult

    data object NotFound : JoinRoomResult

    data object Full : JoinRoomResult

    data object Offline : JoinRoomResult
}

/** the short form of a new player character, the rest is filled in the sheet later */
data class MyCharacter(
    val name: String,
    val characterClass: String,
    val race: String,
    val level: Int?,
    val hpMax: Int?,
)

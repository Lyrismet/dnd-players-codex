package com.lyrismet.incadent.feature.campaign.domain

/** what keeps the name of a room campaign in step with its room */
sealed interface RoomNameStep {
    /** the owner renamed the campaign, the room takes the name */
    data class Send(
        val name: String,
    ) : RoomNameStep

    /** the owner renamed the room, this member's campaign takes the name */
    data class Take(
        val name: String,
    ) : RoomNameStep
}

/** the owner's campaign name is the room's, everyone else follows the room, null while the two agree */
fun roomNameStep(
    campaignName: String,
    roomName: String,
    ownerUid: String,
    myUid: String,
): RoomNameStep? =
    when {
        roomName.isBlank() || campaignName == roomName -> null
        ownerUid == myUid -> RoomNameStep.Send(campaignName)
        else -> RoomNameStep.Take(roomName)
    }

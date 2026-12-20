package com.lyrismet.incadent.feature.campaign.domain.model

import com.lyrismet.incadent.feature.campaign.domain.room.roomCodeDaysLeft

/** the room a campaign is shared through, [isOwner] when this account created it */
data class CampaignRoom(
    val roomId: String,
    val isOwner: Boolean,
    /** epoch milliseconds this device learned the owner deleted the room, null while the room is there */
    val goneAt: Long? = null,
)

/** how long the read-only copy of a deleted room stays on the phone */
const val ROOM_COPY_DAYS = 14

/** how long the read-only copy of a deleted room stays, in milliseconds */
const val ROOM_COPY_MILLIS = ROOM_COPY_DAYS * 24 * 60 * 60 * 1000L

/** whole days the copy still has, a part of a day counts as one */
fun CampaignRoom.copyDaysLeft(now: Long): Int =
    goneAt?.let { roomCodeDaysLeft(it + ROOM_COPY_MILLIS, now).coerceAtMost(ROOM_COPY_DAYS) } ?: 0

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

/** the party record a member left behind, found by account when they come back - [playerName] as the room had it */
data class FormerCard(
    val characterKey: String,
    val playerName: String,
)

/** how joining by code ended - a code that is unknown or too old reads the same, a new one is needed either way */
sealed interface JoinRoomResult {
    /** [others] are the names of the members besides this account, [card] is theirs from before they left */
    data class Joined(
        val campaignId: String,
        val name: String,
        val others: List<String>,
        val card: FormerCard? = null,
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

/** the most people a room holds, the owner included */
const val ROOM_MAX_MEMBERS = 8

/** a member of a room as the room sheet shows them, [left] once they are no longer in it */
data class RoomParticipant(
    val uid: String,
    val name: String,
    val isOwner: Boolean = false,
    val isMe: Boolean = false,
    val left: Boolean = false,
    // the key of the member's own party record, empty while they have no character
    val characterKey: String = "",
    val showCharacter: Boolean = true,
    val allowEdits: Boolean = true,
    val signByCharacter: Boolean = false,
) {
    val hiddenFromMe: Boolean get() = !showCharacter && !isMe
}

/** the room as the server last told it, members who left come after the ones inside */
data class RoomDetails(
    val isOwner: Boolean,
    val invite: RoomInvite,
    val members: List<RoomParticipant>,
) {
    val memberCount: Int get() = members.count { !it.left }
}

/** the switches a member sets for themselves, everyone in the room sees them */
enum class RoomSetting { SHOW_CHARACTER, ALLOW_EDITS, SIGN_BY_CHARACTER }

/** how a change of the room ended, only [DONE] changed anything */
enum class RoomActionResult { DONE, OFFLINE, FAILED }

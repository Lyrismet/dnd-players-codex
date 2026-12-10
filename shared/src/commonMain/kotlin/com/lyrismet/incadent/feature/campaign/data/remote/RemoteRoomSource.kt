package com.lyrismet.incadent.feature.campaign.data.remote

import kotlinx.coroutines.flow.Flow

/** what a new room starts with - the owner is its first member, [sourceKey] is the key of the campaign it copies */
data class NewRoom(
    val roomId: String,
    val ownerUid: String,
    val ownerName: String,
    val name: String,
    val code: String,
    val expiresAt: Long,
    val sourceKey: String,
)

/** how a write to the server ended, [Offline] when it could not reach it in time */
enum class RoomWrite { DONE, DENIED, OFFLINE }

/** what a code points at, a code past its time is [Missing] like one never given */
sealed interface CodeLookup {
    data class Found(
        val roomId: String,
    ) : CodeLookup

    data object Missing : CodeLookup

    data object Offline : CodeLookup
}

/** a member of a room by account */
data class RoomMember(
    val uid: String,
    val name: String,
)

/** the room documents `rooms/{roomId}`, its members and `codes/{code}` (see firebase/firestore.rules) */
interface RemoteRoomSource {
    /** the room, its owner as a member and its code in one batch */
    suspend fun create(room: NewRoom): RoomWrite

    suspend fun findCode(code: String): CodeLookup

    /** adds [uid] to the room with the code it was given, the member count goes up in the same batch */
    suspend fun join(
        roomId: String,
        uid: String,
        name: String,
        code: String,
    ): RoomWrite

    /** the room's name and members once this account is one of them, null when it cannot read the room */
    suspend fun read(roomId: String): Pair<String, List<RoomMember>>?

    fun observeMemberCount(roomId: String): Flow<Int?>

    suspend fun setShowCharacter(
        roomId: String,
        uid: String,
        show: Boolean,
    )
}

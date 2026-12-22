package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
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
    val characterKey: String = "",
    val showCharacter: Boolean = true,
    val allowEdits: Boolean = true,
    val signByCharacter: Boolean = false,
)

/** the room document with its members and the ones who left, [codeExpiresAt] in epoch milliseconds */
data class RemoteRoom(
    val ownerUid: String,
    val code: String,
    val codeExpiresAt: Long,
    val members: List<RoomMember>,
    val former: List<RoomMember>,
    val name: String = "",
)

/** `rooms/{roomId}` with its members and those who left, and `codes/{code}` (see firebase/firestore.rules) */
interface RemoteRoomSource {
    /** the owner gives the room the name of their campaign */
    suspend fun rename(
        roomId: String,
        name: String,
    ): RoomWrite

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

    /** the room's name and members once this account is one of them, null for a room it cannot read or a deleted one */
    suspend fun read(roomId: String): Pair<String, List<RoomMember>>?

    fun observeMemberCount(roomId: String): Flow<Int?>

    /** the room as it is now and on every change, null when this account cannot read it */
    fun observe(roomId: String): Flow<RemoteRoom?>

    /** whether the server is reached and still lets this account into the room */
    fun observeLink(roomId: String): Flow<RoomLink>

    /** one of [uid]'s own switches, queued while offline */
    suspend fun setSetting(
        roomId: String,
        uid: String,
        setting: RoomSetting,
        on: Boolean,
    )

    /** the key of [uid]'s own party record, queued while offline */
    suspend fun setCharacterKey(
        roomId: String,
        uid: String,
        key: String,
    )

    /** takes [uid] out of the room and keeps them in the list of those who left, never queued while offline */
    suspend fun remove(
        roomId: String,
        uid: String,
    ): RoomWrite

    /** the record [uid] left behind in the room, read once they are a member again, null when there is none */
    suspend fun readFormer(
        roomId: String,
        uid: String,
    ): RoomMember?

    /** [uid] took their old card back, the "не в комнате" row goes away, queued while offline */
    suspend fun clearFormer(
        roomId: String,
        uid: String,
    )

    /** swaps the room's code, [RoomWrite.DENIED] when [code] is taken by another room */
    suspend fun resetCode(
        roomId: String,
        code: String,
        expiresAt: Long,
    ): RoomWrite

    /**
     * marks the room deleted and clears its code, never queued while offline. The room stays on the server as a backup,
     * every member's device learns of the deletion and keeps a read-only copy for a while
     */
    suspend fun delete(roomId: String): RoomWrite

    /** stamps the end of the backup on the members of a deleted room, the ones who left and [collections] */
    suspend fun stampPurge(
        roomId: String,
        collections: List<String>,
    ): RoomWrite
}

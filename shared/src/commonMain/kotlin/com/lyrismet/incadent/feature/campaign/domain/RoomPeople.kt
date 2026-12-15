package com.lyrismet.incadent.feature.campaign.domain

import com.lyrismet.incadent.feature.campaign.domain.model.RoomParticipant

/** how many colors a room's players are told apart by */
const val PLAYER_COLORS = 6

/** who is who in a room, the name a note is signed with and what this account may do with a note of someone else */
class RoomPeople(
    private val members: List<RoomParticipant>,
    // the name of each party record by its key, the signature of a player who signs by character
    private val characterNames: Map<String, String> = emptyMap(),
) {
    private val me: RoomParticipant? = members.firstOrNull { it.isMe }

    val myUid: String get() = me?.uid.orEmpty()

    /** the party records other players of the room took as their own, nobody else may take them */
    val takenCharacterKeys: Set<String> =
        members.filter { !it.isMe && !it.left && it.characterKey.isNotEmpty() }.mapTo(
            mutableSetOf(),
        ) { it.characterKey }

    /** the name [uid] signs with, empty for an account the room does not know */
    fun nameOf(uid: String): String {
        val member = members.firstOrNull { it.uid == uid } ?: return ""
        val character = if (member.signByCharacter) characterNames[member.characterKey] else null
        return character?.takeIf { it.isNotBlank() } ?: member.name
    }

    /** the same color for the same account on every device, the order of the room does not matter */
    fun colorIndexOf(uid: String): Int =
        members
            .map { it.uid }
            .sorted()
            .indexOf(uid)
            .coerceAtLeast(0) % PLAYER_COLORS

    /** a note without an author is this account's own, the sync stamps it with the account later */
    fun isMine(authorUid: String): Boolean = authorUid.isEmpty() || authorUid == myUid

    /** the author may close their notes for edits, a member who left keeps the setting they had */
    fun canEdit(authorUid: String): Boolean =
        isMine(authorUid) || members.firstOrNull { it.uid == authorUid }?.allowEdits != false

    /** only own notes, the owner also deletes the notes of a member who left */
    fun canDelete(authorUid: String): Boolean =
        isMine(authorUid) || (me?.isOwner == true && members.firstOrNull { it.uid == authorUid }?.left == true)
}

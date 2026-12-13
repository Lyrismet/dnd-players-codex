package com.lyrismet.incadent.feature.campaign.data

import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRoom
import com.lyrismet.incadent.feature.campaign.data.remote.RoomMember
import com.lyrismet.incadent.feature.campaign.domain.model.RoomDetails
import com.lyrismet.incadent.feature.campaign.domain.model.RoomInvite
import com.lyrismet.incadent.feature.campaign.domain.model.RoomParticipant

/** the server's room as the account [uid] sees it, the owner first and those who left last */
internal fun RemoteRoom.toDetails(uid: String): RoomDetails {
    fun RoomMember.toParticipant(left: Boolean) =
        RoomParticipant(
            uid = this.uid,
            name = name,
            isOwner = this.uid == ownerUid,
            isMe = this.uid == uid,
            left = left,
            characterKey = characterKey,
            showCharacter = showCharacter,
            allowEdits = allowEdits,
            signByCharacter = signByCharacter,
        )
    val inside = members.map { it.uid }.toSet()
    return RoomDetails(
        isOwner = ownerUid == uid,
        invite = RoomInvite(code, codeExpiresAt),
        members =
            members.map { it.toParticipant(left = false) }.sortedBy { !it.isOwner } +
                former.filter { it.uid !in inside }.map { it.toParticipant(left = true) },
    )
}

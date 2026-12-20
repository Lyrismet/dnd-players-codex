package com.lyrismet.incadent.feature.campaign.domain.model

/** where the open room campaign stands with its server */
sealed interface SyncStatus {
    data object Synced : SyncStatus

    data object Syncing : SyncStatus

    data object Offline : SyncStatus

    /** the network is there but [count] changes of this device are still not taken */
    data class Pending(
        val count: Int,
    ) : SyncStatus

    /** it can be retried, [refused] tells a change the server would not take from a sync that stopped */
    data class Failed(
        val refused: Boolean,
    ) : SyncStatus

    /** the room was deleted or this account is no longer in it */
    data object Unavailable : SyncStatus
}

/** the status of the room campaign being synced */
data class RoomSync(
    val campaignId: String,
    val status: SyncStatus,
)

/** what the server last said of the room, [LOST] once this account can no longer read it, [DELETED] by its owner */
enum class RoomLink { CONNECTING, ONLINE, OFFLINE, LOST, DELETED }

/** the room cannot be read any more, whether access was lost or the owner deleted it */
fun RoomLink.isGone(): Boolean = this == RoomLink.LOST || this == RoomLink.DELETED

/** this device's own writes not taken yet, whether one was [refused] and whether the sync itself is [broken] */
data class SendState(
    val waiting: Int = 0,
    val refused: Boolean = false,
    val broken: Boolean = false,
)

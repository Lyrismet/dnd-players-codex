package com.lyrismet.incadent.feature.campaign.domain.room

import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.domain.model.isGone
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Duration.Companion.seconds

// a first answer from the cache or a short drop is not yet "offline" or a lost room
private val LINK_SETTLE = 3.seconds

// a change the server takes within this time is just being synced, not waiting
private val SEND_SETTLE = 5.seconds

/** the status of a room from its link and this device's writes, bad news is held back until it lasts */
@OptIn(ExperimentalCoroutinesApi::class)
fun syncStatuses(
    links: Flow<RoomLink>,
    sends: Flow<SendState>,
): Flow<SyncStatus> {
    val settled =
        links.distinctUntilChanged().transformLatest { link ->
            if (link != RoomLink.ONLINE) {
                emit(RoomLink.CONNECTING)
                delay(LINK_SETTLE)
            }
            emit(link)
        }
    val stalled =
        sends.map { it.waiting > 0 }.distinctUntilChanged().transformLatest { waiting ->
            emit(false)
            if (waiting) {
                delay(SEND_SETTLE)
                emit(true)
            }
        }
    return combine(settled, sends, stalled, ::syncStatus).distinctUntilChanged()
}

private fun syncStatus(
    link: RoomLink,
    send: SendState,
    stalled: Boolean,
): SyncStatus =
    when {
        link.isGone() -> SyncStatus.Unavailable
        send.refused -> SyncStatus.Failed(refused = true)
        send.broken -> SyncStatus.Failed(refused = false)
        link == RoomLink.OFFLINE -> SyncStatus.Offline
        link == RoomLink.CONNECTING -> SyncStatus.Syncing
        send.waiting == 0 -> SyncStatus.Synced
        stalled -> SyncStatus.Pending(send.waiting)
        else -> SyncStatus.Syncing
    }

package com.lyrismet.incadent.feature.campaign.data.remote.sync

/** a remote version replaces the local row only when it is newer, the last write wins */
internal fun remoteWins(
    localUpdatedAt: Long?,
    remoteUpdatedAt: Long,
): Boolean = localUpdatedAt == null || remoteUpdatedAt > localUpdatedAt

/** a counter moved by others since [seen] lands on top of the local value, so two players' hits add up */
internal fun mergeCounter(
    local: Long?,
    seen: Long?,
    remote: Long?,
): Long? = if (local != null && seen != null && remote != null) local + (remote - seen) else remote

/** how far the device moved a counter since [seen], null when there is nothing to add to and the value is set */
internal fun counterIncrement(
    local: Long?,
    seen: Long?,
): Long? = if (local != null && seen != null) local - seen else null

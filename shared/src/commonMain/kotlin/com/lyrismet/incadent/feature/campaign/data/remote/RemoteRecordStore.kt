package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonPrimitive

/** one document of a synced collection, [syncedAt] is the server's time of the last write in milliseconds */
data class RemoteRecord(
    val key: String,
    val fields: Map<String, JsonPrimitive>,
    val syncedAt: Long?,
)

/** a write of one document, [fields] are set and [increments] are added on the server so concurrent changes sum up */
data class RecordWrite(
    val key: String,
    val fields: Map<String, JsonPrimitive>,
    val increments: Map<String, Long> = emptyMap(),
)

/** the remote collections the sync engine reads and writes, a path like `rooms/{roomId}/npcs` */
interface RemoteRecordStore {
    /** documents written on the server after [since] and every later change, own pending writes are left out */
    fun listen(
        path: String,
        since: Long,
    ): Flow<List<RemoteRecord>>

    /** documents the server holds of [path] written after [since], read once, empty when it cannot be reached */
    suspend fun fetch(
        path: String,
        since: Long,
    ): List<RemoteRecord>

    /** what the device already holds of [path] including writes still waiting for the network, no server read */
    suspend fun cached(path: String): List<RemoteRecord>

    /** queues the writes, they survive a restart and leave once the network is back */
    suspend fun write(
        path: String,
        writes: List<RecordWrite>,
    )

    /** the documents under [root] written here that the server has not taken yet, and whether it refused one */
    fun observeSending(root: String): Flow<SendState>

    /** whether the server answers for the document at [path], [RoomLink.OFFLINE] while only the cache does */
    fun observeLink(path: String): Flow<RoomLink>

    /** drops the refusals under [root] before their documents are sent again */
    fun forgetRefused(root: String)
}

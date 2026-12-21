package com.lyrismet.incadent.feature.campaign.data.remote.sync

import com.lyrismet.incadent.feature.campaign.data.remote.RecordWrite
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRecord
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRecordStore
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

/** the server, documents by path and key with the time of their last commit */
internal class FakeServer {
    private val clock = MutableStateFlow(0L)
    private val docs = mutableMapOf<String, MutableMap<String, RemoteRecord>>()

    val commits: Flow<Long> = clock

    var writes = 0
        private set

    fun commit(
        path: String,
        write: RecordWrite,
    ) {
        writes++
        val collection = docs.getOrPut(path) { mutableMapOf() }
        val merged = merge(collection[write.key], write)
        collection[write.key] = merged.copy(syncedAt = clock.value + 1)
        clock.value++
    }

    /** the collections that hold a document */
    fun paths(): Set<String> = docs.keys

    fun since(
        path: String,
        since: Long,
    ): List<RemoteRecord> = docs[path].orEmpty().values.filter { (it.syncedAt ?: 0L) > since }
}

/** a field set overwrites, an increment adds to what is there */
internal fun merge(
    old: RemoteRecord?,
    write: RecordWrite,
): RemoteRecord {
    val fields = old?.fields.orEmpty() + write.fields
    val added =
        write.increments.mapValues { (name, step) -> JsonPrimitive((fields[name]?.longOrNull ?: 0L) + step) }
    return RemoteRecord(write.key, fields + added, old?.syncedAt)
}

/** one device's Firestore - its cache and unsent writes live in this object, so a new engine on it is a restart */
internal class FakeDevice(
    private val server: FakeServer,
) : RemoteRecordStore {
    val online = MutableStateFlow(true)
    private val queue = mutableListOf<Pair<String, RecordWrite>>()
    private val cache = mutableMapOf<String, MutableMap<String, RemoteRecord>>()

    var reads = 0
        private set

    override fun listen(
        path: String,
        since: Long,
    ): Flow<List<RemoteRecord>> {
        var last = since
        return combine(server.commits, online) { _, isOnline -> isOnline }
            .filter { it }
            .map {
                flush()
                val docs = server.since(path, last)
                last = maxOf(last, docs.maxOfOrNull { it.syncedAt ?: 0L } ?: last)
                reads += docs.size
                docs.forEach { cache.getOrPut(path) { mutableMapOf() }[it.key] = it }
                docs
            }.filter { it.isNotEmpty() }
    }

    override suspend fun fetch(
        path: String,
        since: Long,
    ): List<RemoteRecord> {
        if (!online.value) return emptyList()
        flush()
        val docs = server.since(path, since)
        reads += docs.size
        docs.forEach { cache.getOrPut(path) { mutableMapOf() }[it.key] = it }
        return docs
    }

    override suspend fun cached(path: String): List<RemoteRecord> = cache[path].orEmpty().values.toList()

    override suspend fun write(
        path: String,
        writes: List<RecordWrite>,
    ) {
        writes.forEach { write ->
            val collection = cache.getOrPut(path) { mutableMapOf() }
            collection[write.key] = merge(collection[write.key], write)
            queue += path to write
        }
        if (online.value) flush()
    }

    private fun flush() {
        val sending = queue.toList()
        queue.clear()
        sending.forEach { (path, write) -> server.commit(path, write) }
    }

    override fun observeSending(root: String): Flow<SendState> = sending

    override fun observeLink(path: String): Flow<RoomLink> =
        online.map { if (it) RoomLink.ONLINE else RoomLink.OFFLINE }

    override fun forgetRefused(root: String) {
        sending.value = SendState()
    }

    val sending = MutableStateFlow(SendState())

    val unsent: Int get() = queue.size
}

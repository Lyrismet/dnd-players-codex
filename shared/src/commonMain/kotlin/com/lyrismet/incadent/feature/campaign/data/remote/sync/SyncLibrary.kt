package com.lyrismet.incadent.feature.campaign.data.remote.sync

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.db.SelectForLibrary
import com.lyrismet.incadent.feature.campaign.data.insertLive
import com.lyrismet.incadent.feature.campaign.data.remote.RecordWrite
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRecord
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRecordStore
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.russhwolf.settings.Settings
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * the account's campaigns under [path], one made or renamed on a device shows on the others, a room comes back to a
 * device without it while [isMember] says the account is still in it. [memory] keeps the own campaigns as this device
 * last sent them, so what changed while the sync was off still goes
 */
@OptIn(ExperimentalTime::class)
internal class SyncLibrary(
    database: AppDatabase,
    private val store: RemoteRecordStore,
    private val path: String,
    private val memory: Settings,
    private val isMember: suspend (roomId: String) -> Boolean,
    private val delete: suspend (campaignId: String) -> Unit,
) {
    private val queries = database.campaignQueries
    private val lock = Mutex()

    // what the server holds, by campaign id
    private val known = mutableMapOf<String, RemoteRecord>()
    private val memoryKey = "sync.library.$path"

    /** lands the account's campaigns the cache holds and sends what changed here while the sync was off */
    suspend fun start() {
        val cached = store.cached(path)
        lock.withLock {
            val local = queries.selectForLibrary().executeAsList().associateBy { it.id }
            val sent = recall()
            // sent from here before and gone from here now, deleted while the sync was off
            val gone = cached.filter { it.key in sent && it.key !in local && !it.isDeleted() }
            // the server still holds what this device sent, a rename made here while off is the newer one
            val stale =
                cached.filter { doc ->
                    val row = local[doc.key]
                    row != null && sent[doc.key] == doc.look() && sent[doc.key] != row.look()
                }
            cached.forEach { known[it.key] = it }
            land(cached - (gone + stale).toSet())
            push(queries.selectForLibrary().executeAsList(), previous = null, gone = gone.map { it.key })
        }
    }

    /** listens to the account and sends the own campaigns on every change, after [start] */
    suspend fun run(): Unit =
        coroutineScope {
            val since =
                known.values
                    .mapNotNull { it.syncedAt }
                    .maxOrNull()
                    ?.minus(CURSOR_MARGIN_MS) ?: 0L
            launch { store.listen(path, since).collect { docs -> lock.withLock { land(docs) } } }
            var previous: List<SelectForLibrary>? = null
            // the caller's dispatcher, the database one in the app
            queries.selectForLibrary().asFlow().mapToList(currentCoroutineContext()).collect { rows ->
                lock.withLock { push(rows, previous) }
                previous = rows
            }
        }

    private suspend fun land(docs: List<RemoteRecord>) {
        docs.forEach { known[it.key] = it }
        val local = queries.selectForLibrary().executeAsList().associateBy { it.id }
        val rooms = local.values.mapNotNullTo(HashSet()) { it.room_id }
        val sent = recall()
        docs.forEach { doc ->
            val row = local[doc.key]
            when {
                doc.key.startsWith(ROOM_KEY) -> landRoom(doc, rooms)
                // a room is kept in step by its room, its old document here is left alone
                row?.room_id != null -> Unit
                // a campaign back from being a room still has the mark it got as one, it is not a deletion
                doc.isDeleted() -> if (row != null && doc.key in sent) delete(row.id)
                row == null -> insert(doc)
                else -> {
                    doc.name()?.takeIf { it != row.name }?.let { queries.rename(it, row.id) }
                    doc.status()?.takeIf { it != row.status }?.let { queries.setStatus(it, row.id) }
                }
            }
        }
    }

    // a room joined on another device, its campaign here gets an id of its own and fills up from the room
    private suspend fun landRoom(
        doc: RemoteRecord,
        rooms: Set<String>,
    ) {
        val roomId = doc.fields[ROOM]?.contentOrNull?.takeUnless { doc.isDeleted() || it in rooms }
        val name = doc.name()
        if (roomId == null || name == null || !isMember(roomId)) return
        val owner = doc.fields[ROOM_OWNER]?.booleanOrNull == true
        queries.transaction { queries.setRoom(roomId, owner, queries.insertLive(name)) }
    }

    private fun insert(doc: RemoteRecord) {
        val name = doc.name() ?: return
        val created = doc.fields[CREATED_AT]?.longOrNull ?: 0L
        val origin = doc.fields[ORIGIN_ID]?.contentOrNull.orEmpty()
        queries.insert(doc.key, name, doc.status() ?: CampaignStatus.LIVE, created, created, origin)
    }

    // sends the own campaigns the server does not hold as they are, and marks the deleted ones
    private suspend fun push(
        rows: List<SelectForLibrary>,
        previous: List<SelectForLibrary>?,
        gone: List<String> = emptyList(),
    ) {
        val now = Clock.System.now().toEpochMilliseconds()
        val own = rows.filter { it.room_id == null }
        val sent = recall()
        val changed = own.filter { isBehind(it, sent) }
        // a room the account is in, by room so each device's campaign of it is one document
        val rooms = rows.filter { it.room_id != null }.associateBy { ROOM_KEY + it.room_id }.filterKeys { it !in known }
        val present = rows.mapTo(HashSet()) { it.id }
        // a campaign deleted from this phone, or one sent before it became a room, a room leaving is not a deletion
        val removed =
            (
                previous.orEmpty().filter { it.room_id == null && it.id !in present }.map { it.id } +
                    rows.filter { it.room_id != null }.map { it.id } +
                    gone
            ).distinct().filter { known[it]?.fields?.get(DELETED)?.booleanOrNull == false }
        val writes =
            changed.map { ownWrite(it, now) } +
                rooms.map { (key, row) -> roomWrite(key, row, now) } +
                removed.map { RecordWrite(it, mapOf(UPDATED to JsonPrimitive(now), DELETED to JsonPrimitive(true))) }
        if (writes.isNotEmpty()) {
            store.write(path, writes)
            writes.forEach { write ->
                known[write.key] =
                    RemoteRecord(
                        write.key,
                        known[write.key]?.fields.orEmpty() + write.fields,
                        known[write.key]?.syncedAt,
                    )
            }
        }
        memory.putString(memoryKey, own.joinToString("\n") { "${it.id}\t${it.look()}" })
    }

    // true when the server does not hold the own campaign [row] as it is here
    private fun isBehind(
        row: SelectForLibrary,
        sent: Map<String, String>,
    ): Boolean {
        val doc = known[row.id] ?: return true
        // marked deleted but not among the own ones [sent] last, so it was a room until now
        return if (doc.isDeleted()) row.id !in sent else doc.look() != row.look()
    }

    private fun ownWrite(
        row: SelectForLibrary,
        now: Long,
    ) = RecordWrite(
        row.id,
        mapOf(
            NAME to JsonPrimitive(row.name),
            STATUS to JsonPrimitive(row.status.name),
            CREATED_AT to JsonPrimitive(row.created_at),
            ORIGIN_ID to JsonPrimitive(row.origin_id),
            UPDATED to JsonPrimitive(now),
            DELETED to JsonPrimitive(false),
        ),
    )

    private fun roomWrite(
        key: String,
        row: SelectForLibrary,
        now: Long,
    ) = RecordWrite(
        key,
        mapOf(
            NAME to JsonPrimitive(row.name),
            ROOM to JsonPrimitive(row.room_id),
            ROOM_OWNER to JsonPrimitive(row.room_owner),
            UPDATED to JsonPrimitive(now),
            DELETED to JsonPrimitive(false),
        ),
    )

    private fun recall(): Map<String, String> =
        memory
            .getString(memoryKey, "")
            .lines()
            .mapNotNull { line -> line.split('\t', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }
            .toMap()

    private fun SelectForLibrary.look() = "${status.name}\t$name"

    private fun RemoteRecord.look() = "${status()?.name}\t${name()}"

    private fun RemoteRecord.isDeleted(): Boolean = fields[DELETED]?.booleanOrNull == true

    private fun RemoteRecord.name(): String? = fields[NAME]?.contentOrNull

    private fun RemoteRecord.status(): CampaignStatus? =
        fields[STATUS]?.contentOrNull?.let { name -> CampaignStatus.entries.firstOrNull { it.name == name } }

    private companion object {
        const val NAME = "name"
        const val STATUS = "status"
        const val ROOM = "roomId"
        const val ROOM_OWNER = "roomOwner"
        const val ROOM_KEY = "room-"
        val CREATED_AT = fieldOf("created_at")
        val ORIGIN_ID = fieldOf("origin_id")
        val UPDATED = fieldOf(UPDATED_AT)
    }
}

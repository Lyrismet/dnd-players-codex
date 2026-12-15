package com.lyrismet.incadent.feature.campaign.data.remote.sync

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.SqlDriver
import co.touchlab.kermit.Logger
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.campaign.data.remote.RecordWrite
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRecord
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRecordStore
import com.lyrismet.incadent.feature.mention.domain.globalizeMentionTokens
import com.lyrismet.incadent.feature.mention.domain.localizeMentionTokens
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.time.Duration.Companion.milliseconds

/** what the device last saw of a document, a newer local row is sent and a counter moves by the difference */
private data class Seen(
    val updatedAt: Long,
    val counters: Map<String, Long?>,
)

/** a document that could not land yet, [force] rewrites it at the same version once its references arrive */
private data class Pending(
    val doc: RemoteRecord,
    val force: Boolean,
)

private enum class Applied { DONE, PARTLY, WAITING }

/** what a batch of outgoing rows needs to name its references by key */
private class OutgoingKeys(
    val refs: Map<String, Map<Long, String>>,
    val links: Map<Long, List<String>>,
    val mentions: Map<EntityKind, Map<Long, String>>,
)

/** keeps one campaign and the documents under [root] in step, the newer version of a record wins */
@Suppress("TooManyFunctions")
internal class SyncEngine(
    private val database: Transacter,
    private val driver: SqlDriver,
    private val store: RemoteRecordStore,
    private val root: String,
    campaignId: String,
    private val uid: String,
) {
    private val zone = TimeZone.currentSystemDefault()
    private val local = SyncLocal(driver, campaignId)
    private val mirror = SYNC_TABLES.associateWith { mutableMapOf<String, Seen>() }
    private val pending = SYNC_TABLES.associateWith { mutableMapOf<String, Pending>() }
    private val lock = Mutex()

    // documents sent and received since the start, the debug log shows them against the daily quota
    private var writes = 0
    private var reads = 0

    @OptIn(FlowPreview::class)
    suspend fun run(): Unit =
        coroutineScope {
            val cached = SYNC_TABLES.map { table -> async { table to store.cached(path(table)) } }.awaitAll().toMap()
            // the cache also repairs links whose records arrived after them in an earlier run
            lock.withLock { land(cached, force = true) }
            push()
            SYNC_TABLES.forEach { table ->
                // a margin of a minute catches writes the server committed out of order
                val since =
                    cached
                        .getValue(table)
                        .mapNotNull { it.syncedAt }
                        .maxOrNull()
                        ?.minus(CURSOR_MARGIN_MS) ?: 0L
                launch {
                    store.listen(path(table), since).collect { docs ->
                        lock.withLock {
                            reads += docs.size
                            land(mapOf(table to docs), force = false)
                        }
                        log()
                    }
                }
            }
            try {
                localChanges().debounce(PUSH_DELAY).collect { push() }
            } finally {
                // leaving the campaign sends what is still waiting for the delay
                withContext(NonCancellable) { push() }
            }
        }

    /** sends every row newer than what the server was last seen holding */
    private suspend fun push() {
        lock.withLock {
            val outgoing =
                database.transactionWithResult {
                    local.stampAuthor(uid)
                    SYNC_TABLES.associateWith(::outgoing)
                }
            outgoing.forEach { (table, list) ->
                if (list.isNotEmpty()) {
                    store.write(path(table), list)
                    writes += list.size
                }
            }
        }
        log()
    }

    private fun path(table: SyncTable) = "$root/${table.collection}"

    private fun log() = Logger.withTag(TAG).d { "$root writes $writes reads $reads" }

    // the driver takes the tables as varargs, the array is a handful of names
    @Suppress("SpreadOperator")
    private fun localChanges(): Flow<Unit> =
        callbackFlow {
            val listener = Query.Listener { trySend(Unit) }
            driver.addListener(*WATCHED_TABLES, listener = listener)
            awaitClose { driver.removeListener(*WATCHED_TABLES, listener = listener) }
        }

    private fun outgoing(table: SyncTable): List<RecordWrite> {
        val seen = mirror.getValue(table)
        val changed = local.rows(table).filter { row -> seen[row.key]?.let { row.updatedAt > it.updatedAt } ?: true }
        if (changed.isEmpty()) return emptyList()
        val keys =
            OutgoingKeys(
                refs =
                    table.refs.values
                        .toSet()
                        .associateWith(local::keys),
                links =
                    table.links
                        ?.let { links ->
                            val targets = local.keys(links.otherTable)
                            local.links(table).mapValues { (_, ids) -> ids.mapNotNull(targets::get).sorted() }
                        }.orEmpty(),
                mentions = if (table == NOTES) mentionKeys() else emptyMap(),
            )
        return changed.map { stampable ->
            // a record the server already holds goes out as an edit of this account, a new one is not an edit
            val row =
                if (table.tracksEditor &&
                    seen[stampable.key] != null
                ) {
                    local.stampEditor(table, stampable, uid)
                } else {
                    stampable
                }
            val write = toWrite(table, row, seen[row.key], keys)
            seen[row.key] = Seen(row.updatedAt, table.counters.associateWith { row.values[it]?.longOrNull })
            write
        }
    }

    private fun toWrite(
        table: SyncTable,
        row: LocalRow,
        before: Seen?,
        keys: OutgoingKeys,
    ): RecordWrite {
        val fields = mutableMapOf<String, JsonPrimitive>()
        val increments = mutableMapOf<String, Long>()
        row.values.forEach { (column, value) ->
            val target = table.refs[column]
            val step = counterIncrement(value.longOrNull, before?.counters?.get(column))
            when {
                column in table.counters && step != null -> if (step != 0L) increments[fieldOf(column)] = step
                target != null ->
                    fields[fieldOf(column)] =
                        JsonPrimitive(value.longOrNull?.let { keys.refs.getValue(target)[it] })
                column == NOTE_BODY && table == NOTES ->
                    fields[fieldOf(column)] =
                        JsonPrimitive(globalizeMentionTokens(value.content) { keys.mentions[it.type]?.get(it.id) })
                column in table.moments -> fields[fieldOf(column)] = momentOut(value, zone)
                else -> fields[fieldOf(column)] = value
            }
        }
        table.links?.let { links ->
            fields[links.field] = JsonPrimitive(keys.links[row.id].orEmpty().joinToString(","))
        }
        return RecordWrite(row.key, fields, increments)
    }

    private fun mentionKeys(): Map<EntityKind, Map<Long, String>> =
        EntityKind.entries.associateWith { kind -> mentionTable(kind)?.let(local::keys).orEmpty() }

    @Suppress("SpreadOperator")
    private fun land(
        batch: Map<SyncTable, List<RemoteRecord>>,
        force: Boolean,
    ) {
        database.transaction {
            batch.forEach { (table, docs) ->
                val waiting = pending.getValue(table)
                docs.forEach { waiting[it.key] = Pending(it, force) }
            }
            drainPending()
            localizeWaitingNotes()
        }
        driver.notifyListeners(*WATCHED_TABLES)
    }

    // a document whose references have not arrived waits, it lands once a later batch brings them
    private fun drainPending() {
        do {
            val progress = SYNC_TABLES.map(::drainOnce).any { it }
        } while (progress)
    }

    private fun drainOnce(table: SyncTable): Boolean {
        val waiting = pending.getValue(table)
        var progress = false
        waiting.values.toList().forEach { item ->
            when (applySafely(table, item)) {
                Applied.DONE -> {
                    waiting.remove(item.doc.key)
                    progress = true
                }
                Applied.PARTLY -> {
                    progress = progress || !item.force
                    waiting[item.doc.key] = item.copy(force = true)
                }
                Applied.WAITING -> Unit
            }
        }
        return progress
    }

    private fun applySafely(
        table: SyncTable,
        item: Pending,
    ): Applied =
        local.atomically { apply(table, item.doc, item.force) }.getOrElse { error ->
            // a document another client wrote wrong must not stop the rest
            Logger.withTag(TAG).w(error) { "$root dropped ${table.collection}/${item.doc.key}" }
            Applied.DONE
        }

    @Suppress("ReturnCount", "CyclomaticComplexMethod", "LongMethod")
    private fun apply(
        table: SyncTable,
        doc: RemoteRecord,
        force: Boolean,
    ): Applied {
        val remoteUpdatedAt = doc.fields[fieldOf(UPDATED_AT)]?.longOrNull ?: return Applied.DONE
        val row = local.find(table, doc.key)
        val seen = mirror.getValue(table)
        val before = seen[doc.key]
        val wins = remoteWins(row?.updatedAt, remoteUpdatedAt) || (force && row?.updatedAt == remoteUpdatedAt)
        val remoteCounters = table.counters.associateWith { doc.fields[fieldOf(it)]?.longOrNull }
        val counters =
            table.counters.associateWith { column ->
                // nothing seen yet and the row is newer, so the change since the server's value is the device's own
                val base = before?.counters?.get(column) ?: remoteCounters.getValue(column).takeUnless { wins }
                mergeCounter(row?.values[column]?.longOrNull, base, remoteCounters.getValue(column))
            }
        // a counter the device moved and has not sent yet keeps the row due for the next push
        val unsent = row != null && counters != remoteCounters
        val seenNow = Seen(if (unsent) remoteUpdatedAt - 1 else remoteUpdatedAt, remoteCounters)
        if (!wins) {
            if (row != null && counters.any { (column, value) -> row.values[column]?.longOrNull != value }) {
                local.update(
                    table,
                    row.id,
                    counters.mapValues { JsonPrimitive(it.value) } + (UPDATED_AT to JsonPrimitive(row.updatedAt)),
                )
            }
            // the server holds an older version than the device, so the local one goes out again
            seen[doc.key] = seenNow
            return Applied.DONE
        }
        var missing = false
        val values = mutableMapOf<String, JsonPrimitive>()
        local.columns(table).forEach { column ->
            val field = doc.fields[fieldOf(column.name)] ?: return@forEach
            val target = table.refs[column.name]
            values[column.name] =
                when {
                    column.name in table.counters -> JsonPrimitive(counters[column.name])
                    column.name in table.moments -> momentIn(field, zone)
                    target == null -> field
                    else -> {
                        val key = field.contentOrNull
                        val id = key?.let { local.idOf(target, it) }
                        if (key != null && id == null) {
                            if (column.notNull) return Applied.WAITING
                            missing = true
                        }
                        JsonPrimitive(id)
                    }
                }
        }
        if (table == NOTES) {
            values[NOTE_BODY]?.contentOrNull?.let { values[NOTE_BODY] = JsonPrimitive(localize(it)) }
        }
        if (row == null) {
            local.insert(table, doc.key, values)
        } else if (values.any { (column, value) -> row.values[column] != value }) {
            // a forced repeat of the version the row already holds writes nothing
            if (table == NOTES && row.values[NOTE_BODY] != values[NOTE_BODY]) local.keepPreviousBody(row.id)
            val toWrite = if (table.tracksEditor && table != NOTES) keepPrevious(table, row, values) else values
            local.update(table, row.id, toWrite)
        }
        table.links?.let { links ->
            val id = row?.id ?: local.idOf(table.table, doc.key) ?: return@let
            val keys =
                doc.fields[links.field]
                    ?.contentOrNull
                    .orEmpty()
                    .split(',')
                    .filter(String::isNotEmpty)
            val ids = keys.mapNotNull { local.idOf(links.otherTable, it) }
            if (ids.size < keys.size) missing = true
            local.setLinks(links, id, ids)
        }
        seen[doc.key] = seenNow
        return if (missing) Applied.PARTLY else Applied.DONE
    }

    // the old values of the fields the remote edit changes, counters are left out as players move them together
    private fun keepPrevious(
        table: SyncTable,
        row: LocalRow,
        values: Map<String, JsonPrimitive>,
    ): Map<String, JsonPrimitive> {
        val changed =
            values.filter { (column, value) ->
                column !in NOT_PREVIOUS && column !in table.counters && row.values[column] != value
            }
        // a change of counters alone (hit points) is not an edit of the record
        if (changed.isEmpty()) return values - EDITED_BY - EDITED_AT
        val previous = JsonObject(changed.keys.associateWith { row.values.getValue(it) })
        local.keepPreviousFields(table, row.id, previous.toString())
        return values
    }

    private fun localize(body: String): String =
        localizeMentionTokens(body) { kind, key -> mentionTable(kind)?.let { local.idOf(it, key) } }

    // a mention that came before its record reads as "?" until the record lands
    private fun localizeWaitingNotes() {
        local.waitingNotes(NOTES).forEach { row ->
            val body = row.values[NOTE_BODY]?.contentOrNull ?: return@forEach
            val localized = localize(body)
            if (localized != body) {
                local.update(
                    NOTES,
                    row.id,
                    mapOf(
                        NOTE_BODY to JsonPrimitive(localized),
                        UPDATED_AT to JsonPrimitive(row.updatedAt),
                    ),
                )
            }
        }
    }

    private companion object {
        const val TAG = "Sync"
        val PUSH_DELAY = 2_500.milliseconds
        const val CURSOR_MARGIN_MS = 60_000L
    }
}

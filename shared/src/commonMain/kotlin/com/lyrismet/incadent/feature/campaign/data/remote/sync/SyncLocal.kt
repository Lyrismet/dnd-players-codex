package com.lyrismet.incadent.feature.campaign.data.remote.sync

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import com.lyrismet.incadent.feature.mention.domain.GLOBAL_PREFIX
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

internal enum class ColumnType { INTEGER, TEXT, REAL }

internal data class SyncColumn(
    val name: String,
    val type: ColumnType,
    val notNull: Boolean,
)

/** a row of a synced table, its column values as stored */
internal data class LocalRow(
    val id: Long,
    val key: String,
    val values: Map<String, JsonPrimitive>,
) {
    val updatedAt: Long get() = values[UPDATED_AT]?.longOrNull ?: 0L
}

internal const val UPDATED_AT = "updated_at"

// one small function per kind of statement the engine runs
@Suppress("TooManyFunctions")
/** the synced rows of one campaign read and written by column name, the column list comes from the table itself */
internal class SyncLocal(
    private val driver: SqlDriver,
    private val campaignId: String,
) {
    private val columnCache = mutableMapOf<String, List<SyncColumn>>()

    fun columns(table: SyncTable): List<SyncColumn> =
        columnCache.getOrPut(table.table) {
            query("PRAGMA table_info(${table.table})") { c ->
                val type = columnType(c.getString(TYPE_INDEX).orEmpty())
                type?.let { SyncColumn(c.getString(NAME_INDEX).orEmpty(), it, c.getLong(NOT_NULL_INDEX) == 1L) }
            }.filterNotNull().filter { it.name !in ALWAYS_LOCAL && it.name !in table.localOnly }
        }

    /** every row of [table] in the campaign, soft deleted ones too */
    fun rows(table: SyncTable): List<LocalRow> = select(table, "")

    fun find(
        table: SyncTable,
        key: String,
    ): LocalRow? = select(table, " AND t.origin_id = ?", key).firstOrNull()

    /** runs [block] so that a failure leaves none of its statements behind, the transaction around it goes on */
    fun <T> atomically(block: () -> T): Result<T> {
        execute("SAVEPOINT sync_doc") {}
        return runCatching(block)
            .onFailure { execute("ROLLBACK TO sync_doc") {} }
            .also { execute("RELEASE sync_doc") {} }
    }

    /** the notes still holding a mention of a record that has not arrived */
    fun waitingNotes(notes: SyncTable): List<LocalRow> = select(notes, " AND t.$NOTE_BODY LIKE '%:$GLOBAL_PREFIX%'")

    /** false once the campaign is deleted, its rows go with it */
    fun campaignExists(): Boolean =
        query("SELECT 1 FROM campaign WHERE id = ?", { bindString(0, campaignId) }) { true }.isNotEmpty()

    /** the row of the campaign whose [column] holds [value], for a column the table keeps unique */
    fun findBy(
        table: SyncTable,
        column: String,
        value: Long,
    ): LocalRow? =
        columns(table).firstOrNull { it.name == column }?.let {
            select(table, " AND t.$column = ?", value.toString()).firstOrNull()
        }

    /** the row takes [key] and keeps its edit time */
    fun rekey(
        table: SyncTable,
        row: LocalRow,
        key: String,
    ): LocalRow {
        execute("UPDATE ${table.table} SET $UPDATED_AT = -1 WHERE id = ?") { bindLong(0, row.id) }
        execute("UPDATE ${table.table} SET origin_id = ?, $UPDATED_AT = ? WHERE id = ?") {
            bindString(0, key)
            bindLong(1, row.updatedAt)
            bindLong(2, row.id)
        }
        return row.copy(key = key)
    }

    /** the row gets a new edit time [at], so it goes out as the newest version */
    fun restamp(
        table: SyncTable,
        row: LocalRow,
        at: Long,
    ): LocalRow {
        update(table, row.id, mapOf(UPDATED_AT to JsonPrimitive(at)))
        return row.copy(values = row.values + (UPDATED_AT to JsonPrimitive(at)))
    }

    fun delete(
        table: SyncTable,
        id: Long,
    ) {
        execute("DELETE FROM ${table.table} WHERE id = ?") { bindLong(0, id) }
    }

    /** the body a remote edit is about to replace stays as the note's previous version */
    fun keepPreviousBody(id: Long) {
        execute("UPDATE $NOTE_TABLE SET $NOTE_PREVIOUS_BODY = $NOTE_BODY WHERE id = ?") { bindLong(0, id) }
    }

    /** the fields a remote edit replaces stay as the record's previous values, a JSON object of column to value */
    fun keepPreviousFields(
        table: SyncTable,
        id: Long,
        previous: String,
    ) {
        execute("UPDATE ${table.table} SET $PREVIOUS_FIELDS = ? WHERE id = ?") {
            bindString(0, previous)
            bindLong(1, id)
        }
    }

    /** the row goes out as an edit of [uid], its `updated_at` stays so the edit is not sent twice */
    fun stampEditor(
        table: SyncTable,
        row: LocalRow,
        uid: String,
    ): LocalRow {
        val stamp = mapOf(EDITED_BY to JsonPrimitive(uid), EDITED_AT to JsonPrimitive(row.updatedAt))
        update(table, row.id, stamp + (UPDATED_AT to JsonPrimitive(row.updatedAt)))
        return row.copy(values = row.values + stamp)
    }

    /** id to key of every row of a campaign table, soft deleted ones too */
    fun keys(table: String): Map<Long, String> =
        query("SELECT id, origin_id FROM $table WHERE campaign_id = ?", { bindString(0, campaignId) }) { c ->
            c.getLong(0)?.let { it to c.getString(1).orEmpty() }
        }.filterNotNull().toMap()

    fun idOf(
        table: String,
        key: String,
    ): Long? =
        query("SELECT id FROM $table WHERE campaign_id = ? AND origin_id = ?", {
            bindString(0, campaignId)
            bindString(1, key)
        }) { c -> c.getLong(0) }.firstOrNull()

    /** the other side of every link of the campaign's rows, by own row id */
    fun links(table: SyncTable): Map<Long, List<Long>> {
        val links = table.links ?: return emptyMap()
        return query(
            "SELECT l.${links.ownColumn}, l.${links.otherColumn} FROM ${links.table} l " +
                "JOIN ${table.table} t ON t.id = l.${links.ownColumn} WHERE ${scope(table)}",
            { bindString(0, campaignId) },
        ) { c -> c.getLong(0)?.let { own -> c.getLong(1)?.let { own to it } } }
            .filterNotNull()
            .groupBy({ it.first }, { it.second })
    }

    fun setLinks(
        links: SyncLinks,
        ownId: Long,
        otherIds: List<Long>,
    ) {
        execute("DELETE FROM ${links.table} WHERE ${links.ownColumn} = ?") { bindLong(0, ownId) }
        otherIds.forEach { other ->
            execute("INSERT OR IGNORE INTO ${links.table} (${links.ownColumn}, ${links.otherColumn}) VALUES (?, ?)") {
                bindLong(0, ownId)
                bindLong(1, other)
            }
        }
    }

    /** gives every note of the campaign without an author to [uid], the rules want the author on a new note */
    fun stampAuthor(uid: String) {
        execute(
            "UPDATE $NOTE_TABLE SET $NOTE_AUTHOR = ? WHERE $NOTE_AUTHOR = '' AND $IN_CAMPAIGN_SESSION",
        ) {
            bindString(0, uid)
            bindString(1, campaignId)
        }
    }

    fun insert(
        table: SyncTable,
        key: String,
        values: Map<String, JsonPrimitive>,
    ) {
        val bound = bindable(table, values)
        val owner = if (table.inSession) emptyList() else listOf("campaign_id")
        val names = listOf("origin_id") + owner + bound.map { it.first.name }
        execute("INSERT INTO ${table.table} (${names.joinToString()}) VALUES (${names.joinToString { "?" }})") {
            bindString(0, key)
            if (owner.isNotEmpty()) bindString(1, campaignId)
            bound.forEachIndexed { i, (column, value) -> bind(1 + owner.size + i, column, value) }
        }
    }

    /** writes [values] over row [id] and keeps the `updated_at` among them, the row's own triggers do not restamp it */
    fun update(
        table: SyncTable,
        id: Long,
        values: Map<String, JsonPrimitive>,
    ) {
        // the touch trigger restamps a row whose updated_at did not change, a detour through -1 keeps the remote time
        execute("UPDATE ${table.table} SET $UPDATED_AT = -1 WHERE id = ?") { bindLong(0, id) }
        val bound = bindable(table, values)
        execute("UPDATE ${table.table} SET ${bound.joinToString { "${it.first.name} = ?" }} WHERE id = ?") {
            bound.forEachIndexed { i, (column, value) -> bind(i, column, value) }
            bindLong(bound.size, id)
        }
    }

    private fun select(
        table: SyncTable,
        filter: String,
        key: String? = null,
    ): List<LocalRow> {
        val columns = columns(table)
        val sql =
            "SELECT t.id, t.origin_id, ${columns.joinToString { "t.${it.name}" }} FROM ${table.table} t " +
                "WHERE ${scope(table)}$filter"
        return query(sql, {
            bindString(0, campaignId)
            key?.let { bindString(1, it) }
        }) { c ->
            val values = columns.mapIndexed { i, column -> column.name to c.read(FIRST_VALUE + i, column.type) }.toMap()
            c.getLong(0)?.let { LocalRow(it, c.getString(1).orEmpty(), values) }
        }.filterNotNull()
    }

    private fun scope(table: SyncTable): String =
        if (table.inSession) {
            "t.$IN_CAMPAIGN_SESSION"
        } else {
            "t.campaign_id = ?"
        }

    // a value that does not fit its column is dropped, a missing value of a column that needs one too
    private fun bindable(
        table: SyncTable,
        values: Map<String, JsonPrimitive>,
    ): List<Pair<SyncColumn, JsonPrimitive>> =
        columns(table).mapNotNull { column ->
            values[column.name]?.takeIf { fits(it, column) }?.let { column to it }
        }

    private fun fits(
        value: JsonPrimitive,
        column: SyncColumn,
    ): Boolean {
        if (value is JsonNull) return !column.notNull
        return when (column.type) {
            ColumnType.TEXT -> value.isString
            ColumnType.INTEGER -> value.longOrNull != null || value.booleanOrNull != null
            ColumnType.REAL -> value.doubleOrNull != null
        }
    }

    private fun SqlPreparedStatement.bind(
        index: Int,
        column: SyncColumn,
        value: JsonPrimitive,
    ) {
        when {
            value is JsonNull -> bindString(index, null)
            column.type == ColumnType.TEXT -> bindString(index, value.content)
            column.type == ColumnType.INTEGER ->
                bindLong(index, value.longOrNull ?: value.booleanOrNull?.let { if (it) 1L else 0L })
            else -> bindDouble(index, value.doubleOrNull)
        }
    }

    private fun SqlCursor.read(
        index: Int,
        type: ColumnType,
    ): JsonPrimitive =
        when (type) {
            ColumnType.INTEGER -> JsonPrimitive(getLong(index))
            ColumnType.TEXT -> JsonPrimitive(getString(index))
            ColumnType.REAL -> JsonPrimitive(getDouble(index))
        }

    private fun <T> query(
        sql: String,
        bind: SqlPreparedStatement.() -> Unit = {},
        map: (SqlCursor) -> T,
    ): List<T> =
        driver
            .executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    QueryResult.Value(buildList { while (cursor.next().value) add(map(cursor)) })
                },
                parameters = sql.count { it == '?' },
                binders = bind,
            ).value

    private fun execute(
        sql: String,
        bind: SqlPreparedStatement.() -> Unit,
    ) {
        driver.execute(identifier = null, sql = sql, parameters = sql.count { it == '?' }, binders = bind)
    }
}

// photos are blobs and never travel, an unknown type reads as text
private fun columnType(declared: String): ColumnType? {
    val type = declared.uppercase()
    return when {
        "BLOB" in type -> null
        "INT" in type -> ColumnType.INTEGER
        "REAL" in type || "FLOA" in type || "DOUB" in type -> ColumnType.REAL
        else -> ColumnType.TEXT
    }
}

private const val IN_CAMPAIGN_SESSION = "session_note_id IN (SELECT id FROM $SESSION_TABLE WHERE campaign_id = ?)"

private const val NAME_INDEX = 1
private const val TYPE_INDEX = 2
private const val NOT_NULL_INDEX = 3

// id and key come first in a select of rows
private const val FIRST_VALUE = 2

package com.lyrismet.incadent.feature.codex.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.lyrismet.incadent.core.campaign.CurrentCampaign
import com.lyrismet.incadent.core.campaign.observe
import com.lyrismet.incadent.core.coroutines.DatabaseDispatcher
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.model.RecordEdit
import com.lyrismet.incadent.feature.codex.domain.repository.RecordEditRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private class EditRow(
    val id: Long,
    val edit: RecordEdit,
)

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RecordEditRepositoryImpl(
    private val database: AppDatabase,
    private val driver: SqlDriver,
    private val current: CurrentCampaign,
) : RecordEditRepository {
    private val queries = database.recordEditQueries

    override fun observe(): Flow<Map<Pair<EntityKind, Long>, RecordEdit>> =
        current.observe { campaignId ->
            val sources =
                listOf(
                    EntityKind.NPC to queries.selectNpcEdits(campaignId, ::row),
                    EntityKind.LOCATION to queries.selectPlaceEdits(campaignId, ::row),
                    EntityKind.QUEST to queries.selectQuestEdits(campaignId, ::row),
                    EntityKind.SPECIES to queries.selectSpeciesEdits(campaignId, ::row),
                    EntityKind.PARTY to queries.selectPartyEdits(campaignId, ::row),
                ).map { (kind, query) -> query.rows().map { list -> list.map { kind to it } } }
            combine(sources) { lists -> lists.flatMap { it }.associate { (kind, row) -> (kind to row.id) to row.edit } }
        }

    private fun row(
        id: Long,
        editedBy: String,
        editedAt: Long?,
        previous: String,
    ) = EditRow(id, RecordEdit(editedBy, editedAt, previous))

    private fun Query<EditRow>.rows(): Flow<List<EditRow>> = asFlow().mapToList(DatabaseDispatcher)

    // the values go back as text, the column's own type turns them into numbers again
    override suspend fun revert(
        kind: EntityKind,
        id: Long,
    ) {
        val table = TABLES[kind] ?: return
        withContext(DatabaseDispatcher) {
            database.transaction {
                val previous = readPrevious(table, id)
                if (previous.isEmpty()) return@transaction
                val replaced = readValues(table, id, previous.keys.toList())
                val set = previous.keys.joinToString { "$it = ?" }
                driver.execute(
                    null,
                    "UPDATE $table SET $set, previous_fields = ?, edited_by = '' WHERE id = ?",
                    previous.size + 2,
                ) {
                    previous.values.forEachIndexed { i, value -> bindString(i, value) }
                    bindString(previous.size, JsonObject(replaced.mapValues { (_, v) -> JsonPrimitive(v) }).toString())
                    bindLong(previous.size + 1, id)
                }
            }
            driver.notifyListeners(table)
        }
    }

    private fun readPrevious(
        table: String,
        id: Long,
    ): Map<String, String?> {
        val json =
            driver
                .executeQuery(null, "SELECT previous_fields FROM $table WHERE id = ?", { c ->
                    QueryResult.Value(if (c.next().value) c.getString(0).orEmpty() else "")
                }, 1) { bindLong(0, id) }
                .value
        return RecordEdit("", null, json).previous.filterKeys { it in editableColumns(table) }
    }

    // the names come from another device's document, only a column the table really has is ever written
    private fun editableColumns(table: String): Set<String> =
        driver
            .executeQuery(null, "PRAGMA table_info($table)", { c ->
                QueryResult.Value(buildList { while (c.next().value) c.getString(1)?.let(::add) })
            }, 0)
            .value
            .toSet() - BOOKKEEPING

    private fun readValues(
        table: String,
        id: Long,
        columns: List<String>,
    ): Map<String, String?> =
        driver
            .executeQuery(null, "SELECT ${columns.joinToString()} FROM $table WHERE id = ?", { c ->
                QueryResult.Value(
                    if (c.next().value) {
                        columns
                            .mapIndexed {
                                i,
                                name,
                                ->
                                name to c.getString(i)
                            }.toMap()
                    } else {
                        emptyMap()
                    },
                )
            }, 1) { bindLong(0, id) }
            .value

    private companion object {
        val BOOKKEEPING =
            setOf(
                "id",
                "campaign_id",
                "origin_id",
                "updated_at",
                "deleted",
                "edited_by",
                "edited_at",
                "previous_fields",
            )

        val TABLES =
            mapOf(
                EntityKind.NPC to "npc",
                EntityKind.LOCATION to "location",
                EntityKind.QUEST to "quest",
                EntityKind.SPECIES to "species",
                EntityKind.PARTY to "party_member",
            )
    }
}

package com.lyrismet.incadent.feature.codex.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** the last change of a shared record by another account, who made it, when, and the values it replaced by column */
data class RecordEdit(
    val editedBy: String,
    // epoch milliseconds, null when the editor did not stamp the time
    val editedAt: Long?,
    // a JSON object of column to the value it held before
    val previousFields: String,
) {
    /** the replaced values by column, a null value is a column that was empty */
    val previous: Map<String, String?> =
        runCatching { Json.parseToJsonElement(previousFields) as? JsonObject }
            .getOrNull()
            ?.mapValues { (_, value) -> if (value is JsonNull) null else (value as? JsonPrimitive)?.contentOrNull }
            .orEmpty()
}

/** the records someone other than [myUid] edited between two loads, nothing on the first load ([before] null) */
fun <K> editedByOthers(
    before: Map<K, RecordEdit>?,
    after: Map<K, RecordEdit>,
    myUid: String?,
): Set<K> =
    if (before == null || myUid.isNullOrEmpty()) {
        emptySet()
    } else {
        after.filter { (key, edit) -> before[key] != edit && edit.editedBy != myUid }.keys
    }

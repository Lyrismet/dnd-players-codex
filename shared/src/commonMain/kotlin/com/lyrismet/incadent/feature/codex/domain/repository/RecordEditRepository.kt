package com.lyrismet.incadent.feature.codex.domain.repository

import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.model.RecordEdit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** who changed the records of the open campaign last, and the way to take that change back */
interface RecordEditRepository {
    /** the records changed by an account, by kind and id */
    fun observe(): Flow<Map<Pair<EntityKind, Long>, RecordEdit>>

    /** brings the replaced values back and keeps the ones they replace, so a second call undoes the first */
    suspend fun revert(
        kind: EntityKind,
        id: Long,
    )
}

/** the store of a screen that never shows edits */
object NoRecordEdits : RecordEditRepository {
    override fun observe(): Flow<Map<Pair<EntityKind, Long>, RecordEdit>> = flowOf(emptyMap())

    override suspend fun revert(
        kind: EntityKind,
        id: Long,
    ) = Unit
}

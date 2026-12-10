package com.lyrismet.incadent.feature.campaign.data.remote

import co.touchlab.kermit.Logger
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.util.Date

/** the synced collections in Firestore, its offline cache keeps the unsent writes across a restart */
internal class FirestoreRecordStore(
    private val firestore: FirebaseFirestore,
) : RemoteRecordStore {
    override fun listen(
        path: String,
        since: Long,
    ): Flow<List<RemoteRecord>> =
        callbackFlow {
            val registration =
                firestore
                    .collection(path)
                    .whereGreaterThan(SYNCED_AT, Timestamp(Date(since)))
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            close(error)
                        } else {
                            // own writes come back once the server has them, then with their time
                            val changed =
                                snapshot
                                    ?.documentChanges
                                    .orEmpty()
                                    .filter { it.type != DocumentChange.Type.REMOVED }
                                    .map { it.document }
                                    .filterNot { it.metadata.hasPendingWrites() }
                            if (changed.isNotEmpty()) trySend(changed.map { it.toRecord() })
                        }
                    }
            awaitClose { registration.remove() }
        }.retryWithBackoff("listening to $path")

    override suspend fun cached(path: String): List<RemoteRecord> =
        runCatching {
            firestore
                .collection(path)
                .get(Source.CACHE)
                .await()
                .documents
                .map { it.toRecord() }
        }.getOrElse { emptyList() }

    override suspend fun write(
        path: String,
        writes: List<RecordWrite>,
    ) {
        val collection = firestore.collection(path)
        writes.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { write ->
                val data: Map<String, Any?> =
                    write.fields.mapValues { (_, value) -> value.toFirestore() } +
                        write.increments.mapValues { (_, step) -> FieldValue.increment(step) } +
                        (SYNCED_AT to FieldValue.serverTimestamp())
                batch.set(collection.document(write.key), data, SetOptions.merge())
            }
            // the task ends only when the server answers, offline the write waits in the cache
            batch.commit().addOnFailureListener { Logger.w(it) { "writing $path failed" } }
        }
    }
}

private fun JsonPrimitive.toFirestore(): Any? =
    when {
        this is JsonNull -> null
        isString -> content
        else -> longOrNull ?: doubleOrNull ?: booleanOrNull
    }

private fun DocumentSnapshot.toRecord(): RemoteRecord {
    val fields =
        data
            .orEmpty()
            .filterKeys { it != SYNCED_AT }
            .mapNotNull { (name, value) ->
                when (value) {
                    null -> JsonNull
                    is String -> JsonPrimitive(value)
                    is Number -> JsonPrimitive(value)
                    is Boolean -> JsonPrimitive(value)
                    else -> null
                }?.let { name to it }
            }.toMap()
    val synced = getTimestamp(SYNCED_AT)?.toDate()?.time
    return RemoteRecord(id, fields, synced)
}

private const val SYNCED_AT = "syncedAt"

// a Firestore batch takes at most 500 writes
private const val BATCH_LIMIT = 400

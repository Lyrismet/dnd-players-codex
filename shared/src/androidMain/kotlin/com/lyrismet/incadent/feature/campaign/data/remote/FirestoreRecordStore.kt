package com.lyrismet.incadent.feature.campaign.data.remote

import co.touchlab.kermit.Logger
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.SendState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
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
    // document paths, the task of a write ends only once the server answers
    private val waiting = MutableStateFlow(emptySet<String>())
    private val refused = MutableStateFlow(emptySet<String>())

    override fun observeSending(root: String): Flow<SendState> =
        combine(waiting, refused) { sent, denied ->
            SendState(sent.count { it.startsWith("$root/") }, denied.any { it.startsWith("$root/") })
        }.distinctUntilChanged()

    override fun observeLink(path: String): Flow<RoomLink> =
        callbackFlow {
            val registration =
                firestore.document(path).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    when {
                        error != null -> close(error)
                        snapshot == null -> Unit
                        snapshot.metadata.isFromCache -> trySend(RoomLink.OFFLINE)
                        else -> trySend(RoomLink.ONLINE)
                    }
                }
            awaitClose { registration.remove() }
        }.retryWithBackoff("$path link") { emit(RoomLink.OFFLINE) }.distinctUntilChanged()

    override fun forgetRefused(root: String) {
        refused.update { docs -> docs.filterNot { doc -> doc.startsWith("$root/") }.toSet() }
    }

    // writes queued by an earlier run have no task of their own
    private fun trackQueued(documents: List<DocumentSnapshot>) {
        val queued = documents.filter { it.metadata.hasPendingWrites() }.map { it.reference.path }.toSet()
        if (queued.isEmpty()) return
        waiting.update { it + queued }
        firestore.waitForPendingWrites().addOnSuccessListener { waiting.update { docs -> docs - queued } }
    }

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

    override suspend fun fetch(
        path: String,
        since: Long,
    ): List<RemoteRecord> =
        runCatching {
            firestore
                .collection(path)
                .whereGreaterThan(SYNCED_AT, Timestamp(Date(since)))
                .get(Source.SERVER)
                .await()
                .documents
                .map { it.toRecord() }
        }.getOrElse { emptyList() }

    override suspend fun cached(path: String): List<RemoteRecord> =
        runCatching {
            firestore
                .collection(path)
                .get(Source.CACHE)
                .await()
                .documents
                .also(::trackQueued)
                .map { it.toRecord() }
        }.getOrElse { emptyList() }

    override suspend fun write(
        path: String,
        writes: List<RecordWrite>,
    ) {
        val collection = firestore.collection(path)
        // one write per document, a batch would lose every note with the one the rules reject
        writes.forEach { write ->
            val data: Map<String, Any?> =
                write.fields.mapValues { (_, value) -> value.toFirestore() } +
                    write.increments.mapValues { (_, step) -> FieldValue.increment(step) } +
                    (SYNCED_AT to FieldValue.serverTimestamp())
            val document = "$path/${write.key}"
            waiting.update { it + document }
            // offline the write waits in the cache and the task with it
            collection
                .document(write.key)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    waiting.update { docs -> docs - document }
                    refused.update { docs -> docs - document }
                }.addOnFailureListener { error ->
                    Logger.w(error) { "writing $document failed" }
                    waiting.update { docs -> docs - document }
                    refused.update { docs -> docs + document }
                }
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

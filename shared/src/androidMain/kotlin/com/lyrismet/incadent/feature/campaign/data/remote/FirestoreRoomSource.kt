package com.lyrismet.incadent.feature.campaign.data.remote

import co.touchlab.kermit.Logger
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SnapshotMetadata
import com.google.firebase.firestore.Source
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Date

// a write the server has not confirmed by then stays queued, the person sees "no connection" meanwhile
private const val SERVER_TIMEOUT_MS = 15_000L

/** the rooms, members and codes in Firestore, every check that decides what the person sees asks the server */
@Suppress("TooManyFunctions") // one function per operation of the interface it implements
internal class FirestoreRoomSource(
    private val firestore: FirebaseFirestore,
) : RemoteRoomSource {
    private fun room(roomId: String) = firestore.collection(ROOMS).document(roomId)

    private fun code(code: String) = firestore.collection(CODES).document(code)

    private fun DocumentSnapshot.isLive() =
        (getTimestamp(EXPIRES_AT)?.toDate()?.time ?: 0L) > System.currentTimeMillis()

    override suspend fun create(room: NewRoom): RoomWrite =
        write {
            // the code must be free, a live one of another room would fail the batch anyway
            val taken = code(room.code).get(Source.SERVER).awaitServer()
            if (taken.exists() && taken.isLive()) return@write RoomWrite.DENIED
            val expires = Timestamp(Date(room.expiresAt))
            firestore
                .batch()
                .set(
                    room(room.roomId),
                    mapOf(
                        "ownerUid" to room.ownerUid,
                        "name" to room.name,
                        "code" to room.code,
                        "codeExpiresAt" to expires,
                        "memberCount" to 1L,
                        "sourceKey" to room.sourceKey,
                    ),
                ).set(room(room.roomId).collection(MEMBERS).document(room.ownerUid), member(room.ownerName, room.code))
                .set(code(room.code), mapOf("roomId" to room.roomId, EXPIRES_AT to expires))
                .commit()
                // no time limit, a write cut short would still land later and leave a room nobody holds
                .await()
            RoomWrite.DONE
        }

    override suspend fun findCode(code: String): CodeLookup =
        try {
            val snapshot = code(code).get(Source.SERVER).awaitServer()
            val roomId = snapshot.getString("roomId")
            if (roomId == null || !snapshot.isLive()) CodeLookup.Missing else CodeLookup.Found(roomId)
        } catch (error: FirebaseFirestoreException) {
            Logger.w(error) { "room code lookup failed" }
            val denied = error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            if (denied) CodeLookup.Missing else CodeLookup.Offline
        } catch (_: TimeoutCancellationException) {
            CodeLookup.Offline
        }

    override suspend fun join(
        roomId: String,
        uid: String,
        name: String,
        code: String,
    ): RoomWrite =
        write {
            firestore
                .batch()
                .set(room(roomId).collection(MEMBERS).document(uid), member(name, code))
                .update(room(roomId), "memberCount", FieldValue.increment(1))
                .commit()
                .awaitServer()
            RoomWrite.DONE
        }

    // null only when the rules turn a stranger away, a network failure throws so it never reads as "not a member"
    override suspend fun read(roomId: String): Pair<String, List<RoomMember>>? =
        try {
            val room = room(roomId).get().awaitServer()
            // the backup of a deleted room still lets its members read it
            if (room.contains(DELETED_AT)) {
                null
            } else {
                val members =
                    room(roomId)
                        .collection(MEMBERS)
                        .get()
                        .awaitServer()
                        .documents
                        .map(::toMember)
                room.getString("name").orEmpty() to members
            }
        } catch (error: FirebaseFirestoreException) {
            if (error.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw error
            null
        }

    override fun observeMemberCount(roomId: String): Flow<Int?> {
        val refusal = Refusal()
        return document(roomId, refusal)
            .map { it?.getLong("memberCount")?.toInt() }
            .retryWithBackoff("room $roomId read") { error ->
                refusal.note(error)
                emit(null)
            }.distinctUntilChanged()
    }

    override fun observe(roomId: String): Flow<RemoteRoom?> {
        val refusal = Refusal()
        return combine(
            document(roomId, refusal),
            people(roomId, MEMBERS, refusal),
            people(roomId, FORMER, refusal),
        ) { room, members, former ->
            room?.let {
                RemoteRoom(
                    ownerUid = it.getString("ownerUid").orEmpty(),
                    code = it.getString("code").orEmpty(),
                    codeExpiresAt = it.getTimestamp("codeExpiresAt")?.toDate()?.time ?: 0L,
                    members = members,
                    former = former,
                    name = it.getString("name").orEmpty(),
                )
            }
        }.retryWithBackoff("room $roomId read") { error ->
            refusal.note(error)
            emit(null)
        }.distinctUntilChanged()
    }

    // the server's "no" on the room itself is how a deleted room and an exclusion are told
    override fun observeLink(roomId: String): Flow<RoomLink> =
        callbackFlow {
            val registration =
                room(roomId).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    when {
                        error != null -> close(error)
                        snapshot == null -> Unit
                        snapshot.metadata.isFromCache -> trySend(RoomLink.OFFLINE)
                        !snapshot.exists() -> trySend(RoomLink.LOST)
                        snapshot.contains(DELETED_AT) -> trySend(RoomLink.DELETED)
                        else -> trySend(RoomLink.ONLINE)
                    }
                }
            awaitClose { registration.remove() }
        }.retryWithBackoff("room $roomId link") { error ->
            emit(if (error.isDenied()) RoomLink.LOST else RoomLink.OFFLINE)
        }.distinctUntilChanged()

    private fun document(
        roomId: String,
        refusal: Refusal,
    ): Flow<DocumentSnapshot?> =
        callbackFlow {
            val registration =
                room(roomId).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    when {
                        error != null -> close(error)
                        snapshot == null || refusal.hides(snapshot.metadata) -> Unit
                        else -> trySend(snapshot.takeIf { it.exists() })
                    }
                }
            awaitClose { registration.remove() }
        }

    private fun people(
        roomId: String,
        collection: String,
        refusal: Refusal,
    ): Flow<List<RoomMember>> =
        callbackFlow {
            val registration =
                room(roomId).collection(collection).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    when {
                        error != null -> close(error)
                        snapshot == null || refusal.hides(snapshot.metadata) -> Unit
                        else -> trySend(snapshot.documents.map(::toMember))
                    }
                }
            awaitClose { registration.remove() }
        }

    private fun toMember(document: DocumentSnapshot) =
        RoomMember(
            uid = document.id,
            name = document.getString("name").orEmpty(),
            characterKey = document.getString(CHARACTER_KEY).orEmpty(),
            showCharacter = document.getBoolean(SHOW_CHARACTER) ?: true,
            allowEdits = document.getBoolean(ALLOW_EDITS) ?: true,
            signByCharacter = document.getBoolean(SIGN_BY_CHARACTER) ?: false,
        )

    // both member writes are queued while offline, the cache sends them later
    override suspend fun setSetting(
        roomId: String,
        uid: String,
        setting: RoomSetting,
        on: Boolean,
    ) {
        val field =
            when (setting) {
                RoomSetting.SHOW_CHARACTER -> SHOW_CHARACTER
                RoomSetting.ALLOW_EDITS -> ALLOW_EDITS
                RoomSetting.SIGN_BY_CHARACTER -> SIGN_BY_CHARACTER
            }
        room(roomId).collection(MEMBERS).document(uid).update(field, on)
    }

    override suspend fun setCharacterKey(
        roomId: String,
        uid: String,
        key: String,
    ) {
        room(roomId).collection(MEMBERS).document(uid).update(CHARACTER_KEY, key)
    }

    // a transaction fails without the server, so a removal is never queued to happen later on its own
    override suspend fun remove(
        roomId: String,
        uid: String,
    ): RoomWrite =
        write {
            val member = room(roomId).collection(MEMBERS).document(uid)
            firestore
                .runTransaction { transaction ->
                    val before = transaction.get(member)
                    // already gone, a second removal would take the count down twice
                    if (before.exists()) {
                        val kept = before.data.orEmpty() - "code"
                        transaction.set(room(roomId).collection(FORMER).document(uid), kept)
                        transaction.delete(member)
                        transaction.update(room(roomId), "memberCount", FieldValue.increment(-1))
                    }
                    null
                }.awaitServer()
            RoomWrite.DONE
        }

    override suspend fun readFormer(
        roomId: String,
        uid: String,
    ): RoomMember? =
        try {
            room(roomId)
                .collection(FORMER)
                .document(uid)
                .get(Source.SERVER)
                .awaitServer()
                .takeIf { it.exists() }
                ?.let(::toMember)
        } catch (error: FirebaseFirestoreException) {
            Logger.w(error) { "former member read failed" }
            null
        } catch (_: TimeoutCancellationException) {
            null
        }

    override suspend fun clearFormer(
        roomId: String,
        uid: String,
    ) {
        room(roomId).collection(FORMER).document(uid).delete()
    }

    override suspend fun rename(
        roomId: String,
        name: String,
    ): RoomWrite =
        write {
            room(roomId).update("name", name).awaitServer()
            RoomWrite.DONE
        }

    override suspend fun resetCode(
        roomId: String,
        code: String,
        expiresAt: Long,
    ): RoomWrite =
        write {
            firestore
                .runTransaction { transaction ->
                    val old = transaction.get(room(roomId)).getString("code").orEmpty()
                    val taken = transaction.get(code(code))
                    // an expired code may belong to another room by now, the rules refuse to delete theirs
                    val ownsOld = old.isNotEmpty() && transaction.get(code(old)).getString("roomId") == roomId
                    if (taken.exists() && taken.isLive()) return@runTransaction RoomWrite.DENIED
                    val expires = Timestamp(Date(expiresAt))
                    transaction.update(room(roomId), "code", code, "codeExpiresAt", expires)
                    transaction.set(code(code), mapOf("roomId" to roomId, EXPIRES_AT to expires))
                    if (ownsOld && old != code) transaction.delete(code(old))
                    RoomWrite.DONE
                }.awaitServer()
        }

    override suspend fun delete(roomId: String): RoomWrite =
        write {
            // the server read fails offline before anything is queued
            val snapshot = room(roomId).get(Source.SERVER).awaitServer()
            if (!snapshot.exists()) return@write RoomWrite.DONE
            val code = snapshot.getString("code")
            // marked first, so members see the room is gone and the rules refuse writes, the dead code lets nobody in
            firestore
                .runTransaction { transaction ->
                    val ownsCode = !code.isNullOrEmpty() && transaction.get(code(code)).getString("roomId") == roomId
                    transaction.update(
                        room(roomId),
                        mapOf(
                            DELETED_AT to FieldValue.serverTimestamp(),
                            PURGE_AT to purgeDate(),
                            "code" to "",
                            "codeExpiresAt" to Timestamp(Date(0)),
                        ),
                    )
                    if (ownsCode) transaction.delete(code(code))
                    null
                }.awaitServer()
            RoomWrite.DONE
        }

    override suspend fun stampPurge(
        roomId: String,
        collections: List<String>,
    ): RoomWrite =
        write {
            val purgeAt = purgeDate()
            (collections + FORMER + MEMBERS).forEach { collection ->
                room(roomId)
                    .collection(collection)
                    .get(Source.SERVER)
                    .awaitServer()
                    .documents
                    .chunked(BATCH_LIMIT)
                    .forEach { chunk ->
                        val batch = firestore.batch()
                        chunk.forEach { batch.update(it.reference, PURGE_AT, purgeAt) }
                        batch.commit().awaitServer()
                    }
            }
            RoomWrite.DONE
        }

    // the room stays as a backup until this date, the TTL policy of the project deletes it then
    private fun purgeDate() = Timestamp(Date(System.currentTimeMillis() + BACKUP_DAYS * DAY_MILLIS))

    private fun member(
        name: String,
        code: String,
    ) = mapOf("name" to name, "code" to code, ALLOW_EDITS to true, SHOW_CHARACTER to true)

    private suspend fun <T> Task<T>.awaitServer(): T = withTimeout(SERVER_TIMEOUT_MS) { await() }

    private suspend fun write(block: suspend () -> RoomWrite): RoomWrite =
        try {
            block()
        } catch (error: FirebaseFirestoreException) {
            Logger.w(error) { "room write failed" }
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) RoomWrite.DENIED else RoomWrite.OFFLINE
        } catch (_: TimeoutCancellationException) {
            RoomWrite.OFFLINE
        }

    private companion object {
        const val ROOMS = "rooms"
        const val CODES = "codes"
        const val MEMBERS = "members"
        const val EXPIRES_AT = "expiresAt"
        const val FORMER = "former"
        const val DELETED_AT = "deletedAt"
        const val PURGE_AT = "purgeAt"
        const val BACKUP_DAYS = 30L
        const val DAY_MILLIS = 24 * 60 * 60 * 1000L
        const val CHARACTER_KEY = "characterKey"
        const val SHOW_CHARACTER = "showCharacter"
        const val ALLOW_EDITS = "allowEdits"
        const val SIGN_BY_CHARACTER = "signByCharacter"

        // one write batch takes at most 500 operations
        const val BATCH_LIMIT = 450
    }
}

private fun Throwable.isDenied() =
    (this as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED

/** after the server refused a room a reopened listener answers from the cache first, that old copy is not shown */
private class Refusal {
    @Volatile private var refused = false

    fun note(error: Throwable) {
        if (error.isDenied()) refused = true
    }

    // an answer from the server lifts it, the person is back in the room
    fun hides(metadata: SnapshotMetadata): Boolean {
        if (!metadata.isFromCache) refused = false
        return refused && metadata.isFromCache
    }
}

package com.lyrismet.incadent.feature.campaign.data.remote

import co.touchlab.kermit.Logger
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Date

// a write the server has not confirmed by then stays queued, the person sees "no connection" meanwhile
private const val SERVER_TIMEOUT_MS = 15_000L

/** the rooms, members and codes in Firestore, every check that decides what the person sees asks the server */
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
            val name =
                room(roomId)
                    .get()
                    .awaitServer()
                    .getString("name")
                    .orEmpty()
            val members =
                room(roomId)
                    .collection(MEMBERS)
                    .get()
                    .awaitServer()
                    .documents
                    .map { RoomMember(it.id, it.getString("name").orEmpty()) }
            name to members
        } catch (error: FirebaseFirestoreException) {
            if (error.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw error
            null
        }

    override fun observeMemberCount(roomId: String): Flow<Int?> =
        callbackFlow {
            val registration =
                room(roomId).addSnapshotListener { snapshot, error ->
                    if (error != null) close(error) else trySend(snapshot?.getLong("memberCount")?.toInt())
                }
            awaitClose { registration.remove() }
        }.retryWithBackoff("room $roomId read") { emit(null) }
            .distinctUntilChanged()

    override suspend fun setShowCharacter(
        roomId: String,
        uid: String,
        show: Boolean,
    ) {
        // queued while offline, the cache sends it later
        room(roomId).collection(MEMBERS).document(uid).update(SHOW_CHARACTER, show)
    }

    private fun member(
        name: String,
        code: String,
    ) = mapOf("name" to name, "code" to code, "allowEdits" to true, SHOW_CHARACTER to true)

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
        const val SHOW_CHARACTER = "showCharacter"
    }
}

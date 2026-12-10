package com.lyrismet.incadent.feature.campaign.data.remote

import co.touchlab.kermit.Logger
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.retryWhen

/** reads `entitlements/{uid}`, the client never writes it (see firebase/firestore.rules) */
internal class FirestoreEntitlementSource(
    private val firestore: FirebaseFirestore,
) : RemoteEntitlementSource {
    override fun observeFlags(uid: String): Flow<Set<String>> =
        callbackFlow {
            val registration =
                firestore.collection("entitlements").document(uid).addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        // a listener that reported an error is dead, closing lets retryWhen open a new one
                        close(error)
                    } else {
                        // a missing document means no rights
                        trySend(
                            snapshot
                                ?.data
                                .orEmpty()
                                .filterValues { it == true }
                                .keys,
                        )
                    }
                }
            awaitClose { registration.remove() }
        }.retryWhen { error, attempt ->
            Logger.w(error) { "entitlements read failed" }
            emit(emptySet())
            delay(RETRY_BASE_MS shl attempt.coerceAtMost(MAX_BACKOFF_SHIFT).toInt())
            true
        }
}

private const val RETRY_BASE_MS = 2_000L

// at most about a minute between retries
private const val MAX_BACKOFF_SHIFT = 5L

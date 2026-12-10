package com.lyrismet.incadent.feature.campaign.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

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
        }.retryWithBackoff("entitlements read") { emit(emptySet()) }
}

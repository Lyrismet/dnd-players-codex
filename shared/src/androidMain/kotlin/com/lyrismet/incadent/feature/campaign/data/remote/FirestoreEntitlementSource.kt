package com.lyrismet.incadent.feature.campaign.data.remote

import co.touchlab.kermit.Logger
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
                    if (error != null) Logger.w(error) { "entitlements read failed" }
                    // a missing document or a failed read both mean no rights
                    val flags =
                        snapshot
                            ?.data
                            .orEmpty()
                            .filterValues { it == true }
                            .keys
                    trySend(flags)
                }
            awaitClose { registration.remove() }
        }
}

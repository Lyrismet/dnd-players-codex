package com.lyrismet.incadent.feature.campaign.data.remote

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository

/** Firebase when the build carries its config and the Google web client id, the unavailable stubs otherwise */
actual class RemoteFactory(
    private val application: Application,
) {
    private val firebaseReady = FirebaseApp.getApps(application).isNotEmpty()

    // google-services generates this resource from the config's web OAuth client
    private val webClientId: String? =
        application.resources
            .getIdentifier("default_web_client_id", "string", application.packageName)
            .takeIf { it != 0 }
            ?.let(application::getString)

    private val activities = CurrentActivity(application)

    actual fun auth(): AuthRepository =
        if (firebaseReady && webClientId != null) {
            FirebaseAuthRepository(FirebaseAuth.getInstance(), webClientId, activities)
        } else {
            UnavailableAuthRepository
        }

    actual fun entitlements(): RemoteEntitlementSource =
        if (firebaseReady) FirestoreEntitlementSource(FirebaseFirestore.getInstance()) else UnavailableEntitlementSource

    actual fun records(): RemoteRecordStore =
        if (firebaseReady) FirestoreRecordStore(FirebaseFirestore.getInstance()) else UnavailableRecordStore

    actual fun rooms(): RemoteRoomSource =
        if (firebaseReady) FirestoreRoomSource(FirebaseFirestore.getInstance()) else UnavailableRoomSource
}

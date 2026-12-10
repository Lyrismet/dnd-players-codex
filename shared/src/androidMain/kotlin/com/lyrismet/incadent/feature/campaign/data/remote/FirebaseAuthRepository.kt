package com.lyrismet.incadent.feature.campaign.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import co.touchlab.kermit.Logger
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.lyrismet.incadent.feature.campaign.domain.model.Account
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Google sign-in through Credential Manager, the account itself lives in Firebase Auth */
internal class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val webClientId: String,
    private val activities: CurrentActivity,
) : AuthRepository {
    override val isAvailable: Boolean = true

    override fun observeAccount(): Flow<Account?> =
        callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toAccount()) }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }

    override suspend fun signIn(): SignInResult {
        // offline the Google picker ends as a cancel, so the player would never see the network error
        val activity = activities.activity?.takeIf { it.isOnline() } ?: return SignInResult.Failed
        val request =
            GetCredentialRequest
                .Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
                .build()
        return try {
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            SignInResult.Success
        } catch (_: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (e: GetCredentialException) {
            failed(e)
        } catch (e: GoogleIdTokenParsingException) {
            failed(e)
        } catch (e: FirebaseException) {
            failed(e)
        }
    }

    override suspend fun signOut() {
        auth.signOut()
        // the next sign-in shows the account picker again instead of reusing this account silently
        activities.activity?.let {
            runCatching { CredentialManager.create(it).clearCredentialState(ClearCredentialStateRequest()) }
        }
    }

    private fun failed(e: Exception): SignInResult {
        Logger.w(e) { "google sign-in failed" }
        return SignInResult.Failed
    }
}

private fun Context.isOnline(): Boolean {
    val connectivity = getSystemService(ConnectivityManager::class.java) ?: return true
    return connectivity
        .getNetworkCapabilities(connectivity.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

private fun FirebaseUser.toAccount(): Account =
    Account(uid = uid, name = displayName.orEmpty(), email = email.orEmpty())

package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.model.Account
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

val TestAccount = Account(uid = "u1", name = "Аня", email = "anya@example.com")

/** an account picker that answers with [nextResult], or waits on [pending] when it is set */
class FakeAuthRepository(
    override val isAvailable: Boolean = true,
) : AuthRepository {
    val account = MutableStateFlow<Account?>(null)
    var nextResult: SignInResult = SignInResult.Success
    var pending: CompletableDeferred<SignInResult>? = null
    var signOuts = 0
    var signIns = 0
    var failure: Exception? = null

    override fun observeAccount(): Flow<Account?> = account

    override suspend fun signIn(): SignInResult {
        signIns++
        failure?.let { throw it }
        val result = pending?.await() ?: nextResult
        if (result == SignInResult.Success) account.value = TestAccount
        return result
    }

    override suspend fun signOut() {
        signOuts++
        account.value = null
    }
}

/** flags per uid, a missing uid has none */
class FakeEntitlementSource : RemoteEntitlementSource {
    val flags = MutableStateFlow<Map<String, Set<String>>>(emptyMap())

    override fun observeFlags(uid: String): Flow<Set<String>> = flags.map { it[uid].orEmpty() }
}

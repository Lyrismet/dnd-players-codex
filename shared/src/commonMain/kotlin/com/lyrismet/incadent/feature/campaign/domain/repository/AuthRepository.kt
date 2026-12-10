package com.lyrismet.incadent.feature.campaign.domain.repository

import com.lyrismet.incadent.feature.campaign.domain.model.Account
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import kotlinx.coroutines.flow.Flow

/** the account the shared features run under, signing in is only ever needed for them */
interface AuthRepository {
    /** false where the platform has no sign-in yet, the shared rows are hidden there */
    val isAvailable: Boolean

    fun observeAccount(): Flow<Account?>

    suspend fun signIn(): SignInResult

    suspend fun signOut()
}

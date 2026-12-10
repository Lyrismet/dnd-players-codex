package com.lyrismet.incadent.feature.campaign.domain.model

/** the signed-in Google account, the identity a room knows the player by */
data class Account(
    val uid: String,
    val name: String,
    val email: String,
)

/** how a sign-in attempt ended - a closed account picker is not an error */
sealed interface SignInResult {
    data object Success : SignInResult

    data object Cancelled : SignInResult

    data object Failed : SignInResult
}

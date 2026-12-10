package com.lyrismet.incadent.feature.campaign.presentation.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.feature.campaign.domain.model.Account
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** where the player stands with the shared features - hidden on a platform without sign-in */
sealed interface AccountState {
    data object Hidden : AccountState

    data object SignedOut : AccountState

    data class SignedIn(
        val account: Account,
        val canCreateRooms: Boolean,
    ) : AccountState
}

/** the open account sheet - the Google sign-in or the signed-in account with its sign-out */
sealed interface AccountSheet {
    data class SignIn(
        val busy: Boolean = false,
        val failed: Boolean = false,
    ) : AccountSheet

    data object Details : AccountSheet
}

sealed interface AccountEvent {
    /** the account row - the sign-in sheet while signed out, the account sheet once in */
    data object Opened : AccountEvent

    data object SignInClicked : AccountEvent

    data object SignOutClicked : AccountEvent

    data object Dismissed : AccountEvent
}

@Composable
fun rememberAccountState(
    auth: AuthRepository,
    entitlements: EntitlementRepository,
): AccountState {
    val account by remember { auth.observeAccount() }.collectAsState(initial = null)
    val canCreateRooms by remember { entitlements.observeCanCreateRooms() }.collectAsState(initial = false)
    val current = account
    return when {
        !auth.isAvailable -> AccountState.Hidden
        current == null -> AccountState.SignedOut
        else -> AccountState.SignedIn(current, canCreateRooms)
    }
}

/** the account sheets and their sign-in and sign-out calls */
class AccountController(
    private val auth: AuthRepository,
    private val onSignedOut: () -> Unit = {},
) {
    var sheet by mutableStateOf<AccountSheet?>(null)
        private set

    // the running sign-in outlives a closed sheet, a second one must not start next to it
    private var signing: Job? = null

    fun onEvent(
        event: AccountEvent,
        state: AccountState,
        scope: CoroutineScope,
    ) {
        when (event) {
            AccountEvent.Opened ->
                sheet =
                    if (state is AccountState.SignedIn) {
                        AccountSheet.Details
                    } else {
                        AccountSheet.SignIn(busy = signing?.isActive == true)
                    }
            AccountEvent.SignInClicked -> signIn(scope)
            AccountEvent.SignOutClicked -> {
                sheet = null
                scope.launch {
                    auth.signOut()
                    onSignedOut()
                }
            }
            AccountEvent.Dismissed -> sheet = null
        }
    }

    private fun signIn(scope: CoroutineScope) {
        if (signing?.isActive == true) return
        sheet = AccountSheet.SignIn(busy = true)
        signing =
            scope.launch {
                try {
                    val result = auth.signIn()
                    // the sheet closed while the picker was up, the result has nowhere to show
                    if (sheet !is AccountSheet.SignIn) return@launch
                    sheet =
                        when (result) {
                            SignInResult.Success -> null
                            SignInResult.Cancelled -> AccountSheet.SignIn()
                            SignInResult.Failed -> AccountSheet.SignIn(failed = true)
                        }
                } finally {
                    // a sign-in that threw must not leave the button spinning
                    if ((sheet as? AccountSheet.SignIn)?.busy == true) sheet = AccountSheet.SignIn(failed = true)
                }
            }
    }
}

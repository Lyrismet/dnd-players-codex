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
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ExportScreen
import com.slack.circuit.runtime.screen.Screen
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

    /** the question before signing out, what it says comes from [SignOutFacts] */
    data object SignOut : AccountSheet
}

/** the character of a room campaign a file can keep, the party record of the player */
data class CharacterFile(
    val campaignId: String,
    val memberId: Long,
)

/** the export of this character, the screen the sign-out question opens */
fun CharacterFile.exportScreen(): Screen = ExportScreen(campaignId, memberId)

/** what signing out takes from the phone - the rooms, the changes not sent yet and the room character to export */
data class SignOutFacts(
    val rooms: List<String> = emptyList(),
    val unsent: Int = 0,
    val export: CharacterFile? = null,
)

sealed interface AccountEvent {
    /** the account row - the sign-in sheet while signed out, the account sheet once in */
    data object Opened : AccountEvent

    data object SignInClicked : AccountEvent

    /** the sign-out button of the account sheet, it asks first */
    data object SignOutClicked : AccountEvent

    data object SignOutConfirmed : AccountEvent

    /** the room character goes to a file before signing out, [AccountController] hands it to its export callback */
    data object ExportClicked : AccountEvent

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

/** the rooms on the phone, the unsent changes and the character of the open room, else of the first one */
@Composable
fun rememberSignOutFacts(
    campaigns: CampaignRepository,
    sync: SyncRepository,
): SignOutFacts {
    val all by remember { campaigns.observeAll() }.collectAsState(initial = emptyList())
    val current by remember { campaigns.observeCurrent() }.collectAsState(initial = null)
    val unsent by remember { sync.observeUnsent() }.collectAsState(initial = 0)
    val rooms = all.filter { it.room != null }
    val target = current?.takeIf { it.room != null } ?: rooms.firstOrNull()
    val export = target?.let { campaign -> campaign.player?.let { CharacterFile(campaign.id, it.memberId) } }
    return SignOutFacts(rooms.map { it.name }, unsent, export)
}

/** the account sheets and their sign-in and sign-out calls */
class AccountController(
    private val auth: AuthRepository,
    private val onExport: () -> Unit = {},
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
            AccountEvent.SignOutClicked -> sheet = AccountSheet.SignOut
            AccountEvent.ExportClicked -> {
                onExport()
                sheet = null
            }
            AccountEvent.SignOutConfirmed -> {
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

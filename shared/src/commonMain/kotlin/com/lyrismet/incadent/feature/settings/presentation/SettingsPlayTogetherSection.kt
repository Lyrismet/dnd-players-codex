package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppIconListRow
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountEvent
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountRow
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.feature.campaign.presentation.account.GoogleMark
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.auth_account_title
import incadent.shared.generated.resources.auth_play_together
import incadent.shared.generated.resources.auth_sign_in
import incadent.shared.generated.resources.auth_sign_in_row_hint
import org.jetbrains.compose.resources.stringResource

/** the "ИГРАТЬ ВМЕСТЕ" group at the top - sign in while out, the account once in, nothing without sign-in */
@Composable
internal fun PlayTogetherSection(
    account: AccountState,
    onEvent: (AccountEvent) -> Unit,
) {
    if (account is AccountState.Hidden) return
    SettingsGroup(overline = stringResource(Res.string.auth_play_together)) {
        val open = { onEvent(AccountEvent.Opened) }
        if (account is AccountState.SignedIn) {
            AccountRow(title = stringResource(Res.string.auth_account_title), account = account.account, onClick = open)
        } else {
            AppIconListRow(
                title = stringResource(Res.string.auth_sign_in),
                subtitle = stringResource(Res.string.auth_sign_in_row_hint),
                onClick = open,
            ) { GoogleMark(AppPalette.TextPrimary) }
        }
    }
}

package com.lyrismet.incadent.feature.campaign.presentation.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppIconListRow
import com.lyrismet.incadent.core.designsystem.component.AppListCard
import com.lyrismet.incadent.core.designsystem.component.AppLoader
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.parchmentStrokeIcon
import com.lyrismet.incadent.feature.campaign.domain.model.Account
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.auth_account_personal
import incadent.shared.generated.resources.auth_account_provider
import incadent.shared.generated.resources.auth_account_rooms_only
import incadent.shared.generated.resources.auth_account_title
import incadent.shared.generated.resources.auth_play_together
import incadent.shared.generated.resources.auth_sign_in
import incadent.shared.generated.resources.auth_sign_in_busy
import incadent.shared.generated.resources.auth_sign_in_failed
import incadent.shared.generated.resources.auth_sign_in_footnote
import incadent.shared.generated.resources.auth_sign_in_intro
import incadent.shared.generated.resources.auth_sign_out
import org.jetbrains.compose.resources.stringResource

/** the person outline of the account row and card */
val AccountIcon: ImageVector =
    parchmentStrokeIcon(
        "Account",
        "M15.5 8a3.5 3.5 0 1 1-7 0a3.5 3.5 0 1 1 7 0z",
        "M5 20c.8-3.6 3.6-5.5 7-5.5s6.2 1.9 7 5.5",
    )

/** the open account sheet, nothing while [sheet] is null */
@Composable
fun AccountSheets(
    sheet: AccountSheet?,
    state: AccountState,
    signOut: SignOutFacts,
    onEvent: (AccountEvent) -> Unit,
) {
    val dismiss = { onEvent(AccountEvent.Dismissed) }
    when (sheet) {
        null -> Unit
        is AccountSheet.SignIn -> AppBottomSheet(onDismissRequest = dismiss) { SignInContent(sheet, onEvent) }
        AccountSheet.Details ->
            (state as? AccountState.SignedIn)?.let { signedIn ->
                AppBottomSheet(onDismissRequest = dismiss) { AccountContent(signedIn, onEvent) }
            }
        AccountSheet.SignOut ->
            (state as? AccountState.SignedIn)?.let { SignOutDialog(signOut, it.canCreateRooms, onEvent) }
    }
}

/** the sign-in sheet body on its own, a screenshot test cannot see the sheet window */
@Composable
fun SignInContent(
    sheet: AccountSheet.SignIn,
    onEvent: (AccountEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppSheetColumn(modifier) {
        AppSheetHeader(
            overline = stringResource(Res.string.auth_account_title),
            title = stringResource(Res.string.auth_play_together),
            intro = stringResource(Res.string.auth_sign_in_intro),
            onClose = { onEvent(AccountEvent.Dismissed) },
        )
        if (sheet.failed) {
            Text(
                stringResource(Res.string.auth_sign_in_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = AppPalette.MaroonBright,
            )
        }
        AppButton(
            text = stringResource(if (sheet.busy) Res.string.auth_sign_in_busy else Res.string.auth_sign_in),
            onClick = { onEvent(AccountEvent.SignInClicked) },
            modifier = Modifier.fillMaxWidth(),
            variant = ButtonVariant.Solid,
            size = ButtonSize.Primary,
            enabled = !sheet.busy,
            leading = { color -> if (sheet.busy) AppLoader(size = 18.dp, strokeWidth = 2.dp) else GoogleMark(color) },
        )
        Text(
            stringResource(Res.string.auth_sign_in_footnote),
            modifier = Modifier.fillMaxWidth(),
            fontSize = AppFontSize.Small,
            color = AppPalette.TextTertiary,
            textAlign = TextAlign.Center,
        )
    }
}

/** the signed-in account sheet body on its own, for the screenshot test */
@Composable
fun AccountContent(
    state: AccountState.SignedIn,
    onEvent: (AccountEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppSheetColumn(modifier) {
        AppSheetHeader(
            overline = stringResource(Res.string.auth_play_together),
            title = stringResource(Res.string.auth_account_title),
            onClose = { onEvent(AccountEvent.Dismissed) },
        )
        AppListCard {
            AccountRow(
                title = state.account.name.ifBlank { state.account.email },
                account = state.account,
                onClick = null,
            )
        }
        // what the account gives, the sync right adds the own campaigns and the sheet on every device
        Notice(
            AppPalette.Azure,
            stringResource(
                if (state.canCreateRooms) Res.string.auth_account_personal else Res.string.auth_account_rooms_only,
            ),
        )
        AppButton(
            text = stringResource(Res.string.auth_sign_out),
            onClick = { onEvent(AccountEvent.SignOutClicked) },
            modifier = Modifier.fillMaxWidth(),
            tone = ButtonTone.Maroon,
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Large,
        )
    }
}

/** the signed-in account row with its provider line, a null [onClick] makes it a plain display row */
@Composable
fun AccountRow(
    title: String,
    account: Account,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    AppIconListRow(
        title = title,
        icon = AccountIcon,
        onClick = onClick,
        modifier = modifier,
        subtitle = stringResource(Res.string.auth_account_provider, account.email),
    )
}

/** the "G" before the sign-in label, the mockup's letter rather than the full brand logo */
@Composable
fun GoogleMark(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text("G", modifier = modifier, color = color, fontWeight = FontWeight.Bold, fontSize = AppFontSize.Medium)
}

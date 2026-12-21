package com.lyrismet.incadent.feature.campaign.presentation.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppDialog
import com.lyrismet.incadent.core.designsystem.component.AppNoticeBar
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.action_cancel
import incadent.shared.generated.resources.auth_sign_out_confirm
import incadent.shared.generated.resources.auth_sign_out_export
import incadent.shared.generated.resources.auth_sign_out_no_rooms
import incadent.shared.generated.resources.auth_sign_out_rooms
import incadent.shared.generated.resources.auth_sign_out_saved
import incadent.shared.generated.resources.auth_sign_out_sheet_here
import incadent.shared.generated.resources.auth_sign_out_title
import incadent.shared.generated.resources.auth_sign_out_unsent
import incadent.shared.generated.resources.auth_sign_out_wait
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SignOutDialog(
    facts: SignOutFacts,
    sheetInAccount: Boolean,
    onEvent: (AccountEvent) -> Unit,
) {
    AppDialog(
        onDismissRequest = { onEvent(AccountEvent.Dismissed) },
        borderColor = AppPalette.Maroon.copy(alpha = 0.7f),
    ) {
        SignOutContent(facts, sheetInAccount, onEvent)
    }
}

/** the sign-out question on its own, a screenshot test cannot see the dialog window */
@Composable
fun SignOutContent(
    facts: SignOutFacts,
    sheetInAccount: Boolean,
    onEvent: (AccountEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(Res.string.auth_sign_out_title),
            style = MaterialTheme.typography.headlineMedium,
            color = AppPalette.TextHeading,
        )
        Text(
            if (facts.rooms.isEmpty()) {
                stringResource(Res.string.auth_sign_out_no_rooms)
            } else {
                stringResource(Res.string.auth_sign_out_rooms, facts.rooms.joinToString(", "))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = AppPalette.TextMuted,
        )
        SignOutNotice(facts, sheetInAccount, onEvent)
        val waiting = facts.unsent > 0
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(
                // waiting closes the question, the mark in the header shows the sending
                text = stringResource(if (waiting) Res.string.auth_sign_out_wait else Res.string.action_cancel),
                onClick = { onEvent(AccountEvent.Dismissed) },
                modifier = Modifier.weight(1f),
                tone = if (waiting) ButtonTone.Gold else ButtonTone.Neutral,
                variant = if (waiting) ButtonVariant.Solid else ButtonVariant.Tinted,
                size = ButtonSize.Large,
                contentColor = if (waiting) null else AppPalette.TextPrimary,
            )
            AppButton(
                text = stringResource(Res.string.auth_sign_out_confirm),
                onClick = { onEvent(AccountEvent.SignOutConfirmed) },
                modifier = Modifier.weight(1f),
                tone = ButtonTone.Maroon,
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Large,
            )
        }
    }
}

// what happens to the sheet and the unsent changes, one notice at most
@Composable
private fun SignOutNotice(
    facts: SignOutFacts,
    sheetInAccount: Boolean,
    onEvent: (AccountEvent) -> Unit,
) {
    val export = facts.export
    when {
        facts.unsent > 0 ->
            Notice(
                AppPalette.Wound,
                pluralStringResource(Res.plurals.auth_sign_out_unsent, facts.unsent, facts.unsent),
                mark = "↑${facts.unsent}",
            )
        sheetInAccount -> Notice(AppPalette.EmeraldBright, stringResource(Res.string.auth_sign_out_saved), mark = "✓")
        export != null ->
            Notice(AppPalette.Gold, stringResource(Res.string.auth_sign_out_sheet_here)) {
                AppButton(
                    text = stringResource(Res.string.auth_sign_out_export),
                    onClick = { onEvent(AccountEvent.ExportClicked) },
                    variant = ButtonVariant.Tinted,
                )
            }
    }
}

/** a line of notice text on a tinted bar, with an optional round [mark] before it and an [action] at its end */
@Composable
internal fun Notice(
    color: Color,
    text: String,
    mark: String? = null,
    action: @Composable () -> Unit = {},
) {
    AppNoticeBar(color) {
        if (mark != null) {
            Text(
                mark,
                modifier =
                    Modifier
                        .defaultMinSize(18.dp, 18.dp)
                        .background(color, CircleShape)
                        .padding(horizontal = 4.dp)
                        .wrapContentHeight(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 11.sp),
                color = AppPalette.Background,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = AppPalette.TextPrimary,
        )
        action()
    }
}

package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppDialog
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.FormTextField
import com.lyrismet.incadent.core.designsystem.component.appCard
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.action_cancel
import incadent.shared.generated.resources.action_delete
import incadent.shared.generated.resources.room_delete_body
import incadent.shared.generated.resources.room_delete_name_label
import incadent.shared.generated.resources.room_delete_title
import incadent.shared.generated.resources.room_exclude_body
import incadent.shared.generated.resources.room_exclude_confirm
import incadent.shared.generated.resources.room_exclude_title
import incadent.shared.generated.resources.room_leave_body
import incadent.shared.generated.resources.room_leave_body_character
import incadent.shared.generated.resources.room_leave_confirm
import incadent.shared.generated.resources.room_leave_export
import incadent.shared.generated.resources.room_leave_export_text
import incadent.shared.generated.resources.room_leave_title
import incadent.shared.generated.resources.room_reset_body
import incadent.shared.generated.resources.room_reset_confirm
import incadent.shared.generated.resources.room_reset_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RoomConfirmation(
    dialog: RoomDialog,
    state: RoomState,
) {
    val dismiss = { state.eventSink(RoomSheetEvent.DialogDismissed) }
    AppDialog(onDismissRequest = dismiss, borderColor = AppPalette.Maroon.copy(alpha = 0.7f)) {
        RoomConfirmationContent(dialog, state)
    }
}

/** the body of a confirmation on its own, a screenshot test cannot see the dialog window */
@Composable
fun RoomConfirmationContent(
    dialog: RoomDialog,
    state: RoomState,
    modifier: Modifier = Modifier,
) {
    val words = wordsOf(dialog, state.campaignName, state.myCharacter)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(words.title, style = MaterialTheme.typography.headlineMedium, color = AppPalette.TextHeading)
        Text(words.body, style = MaterialTheme.typography.bodyMedium, color = AppPalette.TextMuted)
        if (dialog is RoomDialog.Exclude) {
            MemberInfo(
                dialog.member,
                Modifier.fillMaxWidth().appCard(AppShapes.Field).padding(10.dp),
            )
        }
        val character = state.myCharacter
        if (dialog is RoomDialog.Leave && character != null) {
            RoomNoticeBar(
                color = AppPalette.Gold,
                text = stringResource(Res.string.room_leave_export_text),
                action = stringResource(Res.string.room_leave_export),
                onClick = { state.eventSink(RoomSheetEvent.LeaveExportClicked) },
            )
        }
        if (dialog is RoomDialog.Delete) {
            FormTextField(
                label = stringResource(Res.string.room_delete_name_label),
                value = dialog.typed,
                onChange = { state.eventSink(RoomSheetEvent.TypedChanged(it)) },
                placeholder = state.campaignName,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(
                text = stringResource(Res.string.action_cancel),
                onClick = { state.eventSink(RoomSheetEvent.DialogDismissed) },
                modifier = Modifier.weight(1f),
                tone = ButtonTone.Neutral,
                size = ButtonSize.Large,
                contentColor = AppPalette.TextPrimary,
            )
            AppButton(
                text = words.confirm,
                onClick = { state.eventSink(RoomSheetEvent.Confirmed) },
                modifier = Modifier.weight(1f),
                tone = ButtonTone.Maroon,
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Large,
                enabled = dialog !is RoomDialog.Delete || state.canDelete,
            )
        }
    }
}

private class ConfirmationWords(
    val title: String,
    val body: String,
    val confirm: String,
)

@Composable
private fun wordsOf(
    dialog: RoomDialog,
    campaignName: String,
    character: String?,
): ConfirmationWords =
    when (dialog) {
        is RoomDialog.ResetCode ->
            ConfirmationWords(
                stringResource(Res.string.room_reset_title),
                stringResource(Res.string.room_reset_body, dialog.code.chunked(CODE_HALF).joinToString(" ")),
                stringResource(Res.string.room_reset_confirm),
            )
        is RoomDialog.Delete ->
            ConfirmationWords(
                stringResource(Res.string.room_delete_title, campaignName),
                stringResource(Res.string.room_delete_body),
                stringResource(Res.string.action_delete),
            )
        RoomDialog.Leave ->
            ConfirmationWords(
                stringResource(Res.string.room_leave_title, campaignName),
                character?.let { stringResource(Res.string.room_leave_body_character, it) }
                    ?: stringResource(Res.string.room_leave_body),
                stringResource(Res.string.room_leave_confirm),
            )
        is RoomDialog.Exclude ->
            ConfirmationWords(
                stringResource(Res.string.room_exclude_title),
                stringResource(Res.string.room_exclude_body),
                stringResource(Res.string.room_exclude_confirm),
            )
    }

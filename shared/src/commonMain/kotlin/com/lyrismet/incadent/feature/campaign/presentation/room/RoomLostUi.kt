package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.ConfirmationDialog
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_excluded_close
import incadent.shared.generated.resources.room_excluded_close_text
import incadent.shared.generated.resources.room_excluded_close_title
import incadent.shared.generated.resources.room_excluded_note
import incadent.shared.generated.resources.room_excluded_save
import incadent.shared.generated.resources.room_excluded_text
import incadent.shared.generated.resources.room_excluded_title
import incadent.shared.generated.resources.room_gone_days
import incadent.shared.generated.resources.room_gone_export
import incadent.shared.generated.resources.room_gone_later
import incadent.shared.generated.resources.room_gone_note
import incadent.shared.generated.resources.room_gone_title
import incadent.shared.generated.resources.room_lost_delete_text
import incadent.shared.generated.resources.room_lost_delete_title
import incadent.shared.generated.resources.room_lost_keep
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** the sheet of a lost room, it waits for an answer so it cannot be swiped past */
@Composable
fun RoomLostUi(
    state: RoomLostState,
    modifier: Modifier = Modifier,
) {
    val lost = state.lost ?: return
    AppBottomSheet(onDismissRequest = {}, onBlockedDismiss = {}) {
        RoomLostContent(state, modifier)
    }
    if (state.confirmingClose && lost is LostRoom.Excluded) CloseConfirmation(lost, state.eventSink)
}

/** the body of the sheet on its own, a screenshot test cannot see the sheet window */
@Composable
fun RoomLostContent(
    state: RoomLostState,
    modifier: Modifier = Modifier,
) {
    val lost = state.lost ?: return
    val sink = state.eventSink
    AppSheetColumn(modifier) {
        SectionOverline(text = lost.campaignName, style = OverlineStyle.Section)
        when (lost) {
            is LostRoom.Excluded -> ExcludedBody(lost, sink)
            is LostRoom.Deleted -> DeletedBody(lost, sink)
        }
        // keeping the campaign is the rare way out, so it is a quiet link under the buttons
        RoomQuietLink(stringResource(Res.string.room_lost_keep)) { sink(RoomLostEvent.KeepClicked) }
    }
}

@Composable
private fun ColumnScope.ExcludedBody(
    lost: LostRoom.Excluded,
    sink: (RoomLostEvent) -> Unit,
) {
    LostTitle(stringResource(Res.string.room_excluded_title))
    LostText(stringResource(Res.string.room_excluded_text))
    if (lost.character != null) {
        InfoNote(stringResource(Res.string.room_excluded_note))
        LostButton(Res.string.room_excluded_save, ButtonVariant.Solid) { sink(RoomLostEvent.SaveCharacterClicked) }
    }
    LostButton(Res.string.room_excluded_close, ButtonVariant.Ghost, ButtonTone.Neutral) {
        sink(RoomLostEvent.CloseClicked)
    }
}

@Composable
private fun ColumnScope.DeletedBody(
    lost: LostRoom.Deleted,
    sink: (RoomLostEvent) -> Unit,
) {
    LostTitle(stringResource(Res.string.room_gone_title))
    LostText(pluralStringResource(Res.plurals.room_gone_days, lost.daysLeft, lost.daysLeft))
    InfoNote(stringResource(Res.string.room_gone_note))
    LostButton(Res.string.room_gone_export, ButtonVariant.Solid) { sink(RoomLostEvent.ExportCampaignClicked) }
    LostButton(Res.string.room_gone_later, ButtonVariant.Ghost, ButtonTone.Neutral) { sink(RoomLostEvent.LaterClicked) }
}

// without a character there is no sheet to lose, so the question is about the campaign itself
@Composable
private fun CloseConfirmation(
    lost: LostRoom.Excluded,
    sink: (RoomLostEvent) -> Unit,
) {
    val withSheet = lost.character != null
    ConfirmationDialog(
        title =
            if (withSheet) {
                stringResource(Res.string.room_excluded_close_title)
            } else {
                stringResource(Res.string.room_lost_delete_title, lost.campaignName)
            },
        text =
            stringResource(if (withSheet) Res.string.room_excluded_close_text else Res.string.room_lost_delete_text),
        onConfirm = { sink(RoomLostEvent.CloseConfirmed) },
        onDismiss = { sink(RoomLostEvent.CloseCancelled) },
        confirmLabel = stringResource(Res.string.room_excluded_close),
    )
}

@Composable
private fun LostTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge.copy(fontSize = AppFontSize.SheetTitle, lineHeight = 31.sp),
        color = AppPalette.TextHeading,
    )
}

@Composable
private fun LostText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = AppPalette.TextDescription)
}

// the round "i" in front of a note, the way the help hints mark theirs
@Composable
private fun InfoNote(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier.padding(top = 2.dp).size(16.dp).border(1.5.dp, AppPalette.TextSecondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("i", color = AppPalette.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = AppPalette.TextPrimary)
    }
}

@Composable
private fun LostButton(
    text: StringResource,
    variant: ButtonVariant,
    tone: ButtonTone = ButtonTone.Gold,
    onClick: () -> Unit,
) {
    AppButton(
        text = stringResource(text),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = variant,
        tone = tone,
        size = ButtonSize.Large,
        contentColor = if (tone == ButtonTone.Neutral) AppPalette.TextPrimary else null,
    )
}

package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.SelectCreateRow
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomEvent
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomSheets
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSections
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetEvent
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSheetState
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.campaign_import_from_file
import incadent.shared.generated.resources.campaign_new
import incadent.shared.generated.resources.campaign_sheet_title
import incadent.shared.generated.resources.room_create
import incadent.shared.generated.resources.room_join
import incadent.shared.generated.resources.room_section_title
import org.jetbrains.compose.resources.stringResource

/** draws whichever campaign sheet or dialog the host is in - the host owns every transition, this only reports taps */
@Composable
fun CampaignSheets(
    sheet: CampaignSheetState,
    onEvent: (CampaignSheetEvent) -> Unit,
) {
    when (sheet) {
        CampaignSheetState.Hidden -> Unit
        is CampaignSheetState.Library -> CampaignLibrarySheet(sheet, onEvent)
        is CampaignSheetState.Create -> CampaignCreateSheet(sheet, onEvent)
        is CampaignSheetState.Rename ->
            CampaignRenameSheet(
                draft = sheet.draft,
                onDraftChange = { onEvent(CampaignSheetEvent.RenameDraftChanged(it)) },
                onSave = { onEvent(CampaignSheetEvent.RenameSaved) },
                onDismiss = { onEvent(CampaignSheetEvent.Dismissed) },
            )
        is CampaignSheetState.Finish -> CampaignFinishDialog(sheet, onEvent)
        is CampaignSheetState.DeleteData -> CampaignDeleteDialog(sheet, onEvent)
        is CampaignSheetState.Room -> RoomSheets(sheet.sheet) { onEvent(CampaignSheetEvent.Room(it)) }
    }
}

@Composable
private fun CampaignLibrarySheet(
    sheet: CampaignSheetState.Library,
    onEvent: (CampaignSheetEvent) -> Unit,
) {
    AppBottomSheet(onDismissRequest = { onEvent(CampaignSheetEvent.Dismissed) }) {
        AppSheetColumn(spacing = 10.dp, scroll = true, header = {
            AppSheetHeader(
                title = stringResource(Res.string.campaign_sheet_title),
                onClose = { onEvent(CampaignSheetEvent.Dismissed) },
            )
        }) {
            CampaignSections(
                library = sheet.library,
                onOpen = { onEvent(CampaignSheetEvent.CampaignClicked(it)) },
                onRename = { onEvent(CampaignSheetEvent.RenameClicked) },
                onFinish = { onEvent(CampaignSheetEvent.FinishClicked) },
                onExport = { onEvent(CampaignSheetEvent.ExportClicked(it)) },
            )
            SelectCreateRow(
                text = stringResource(Res.string.campaign_new),
                onClick = { onEvent(CampaignSheetEvent.NewCampaignClicked) },
            )
            AppButton(
                text = stringResource(Res.string.campaign_import_from_file),
                onClick = rememberImportPicker(onEvent),
                modifier = Modifier.fillMaxWidth(),
                tone = ButtonTone.Neutral,
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Large,
            )
            PlayTogetherSection(sheet.library.playTogether, onEvent)
        }
    }
}

/** the "Играть вместе" rows under the campaigns - create only with the right, join for anyone who can sign in */
@Composable
fun PlayTogetherSection(
    playTogether: PlayTogether,
    onEvent: (CampaignSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (playTogether == PlayTogether.HIDDEN) return
    Column(modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionOverline(
            text = stringResource(Res.string.room_section_title),
            modifier = Modifier.padding(start = 4.dp),
            color = AppPalette.Azure,
            letterSpacing = 0.14.em,
            fontSize = AppFontSize.TinyPlus,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (playTogether == PlayTogether.CREATE_AND_JOIN) {
                AppButton(
                    text = stringResource(Res.string.room_create),
                    onClick = { onEvent(CampaignSheetEvent.Room(RoomEvent.CreateClicked)) },
                    modifier = Modifier.weight(1f),
                    tone = ButtonTone.Neutral,
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.Large,
                )
            }
            AppButton(
                text = stringResource(Res.string.room_join),
                onClick = { onEvent(CampaignSheetEvent.Room(RoomEvent.JoinClicked)) },
                modifier = Modifier.weight(1f),
                tone = ButtonTone.Neutral,
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Large,
            )
        }
    }
}

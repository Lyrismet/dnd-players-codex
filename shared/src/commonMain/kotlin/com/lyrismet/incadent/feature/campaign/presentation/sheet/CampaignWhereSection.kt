package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.RadioOptionRow
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_where_alone
import incadent.shared.generated.resources.room_where_alone_hint
import incadent.shared.generated.resources.room_where_label
import incadent.shared.generated.resources.room_where_together
import incadent.shared.generated.resources.room_where_together_hint
import org.jetbrains.compose.resources.stringResource

// "Где вести" is there only for an account that may create rooms, the other one never sees a room option
@Composable
internal fun CampaignWhereSection(
    sheet: CampaignSheetState.Create,
    onEvent: (CampaignSheetEvent) -> Unit,
) {
    if (!sheet.canCreateRoom) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FormFieldLabel(
            text = stringResource(Res.string.room_where_label),
            color = AppPalette.TextSecondary,
            fontSize = AppFontSize.Caption,
        )
        RadioOptionRow(
            title = stringResource(Res.string.room_where_alone),
            description = stringResource(Res.string.room_where_alone_hint),
            selected = !sheet.together,
            onClick = { onEvent(CampaignSheetEvent.TogetherSelected(false)) },
        )
        RadioOptionRow(
            title = stringResource(Res.string.room_where_together),
            description = stringResource(Res.string.room_where_together_hint),
            selected = sheet.together,
            onClick = { onEvent(CampaignSheetEvent.TogetherSelected(true)) },
        )
    }
}

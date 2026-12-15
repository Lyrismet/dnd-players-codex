package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.sync_close
import incadent.shared.generated.resources.sync_unavailable_text
import incadent.shared.generated.resources.sync_unavailable_title
import org.jetbrains.compose.resources.stringResource

/** the sheet of a lost room, closed only by its button so it cannot be swiped past */
@Composable
fun RoomLostUi(
    state: RoomLostState,
    modifier: Modifier = Modifier,
) {
    if (state.campaignName == null) return
    AppBottomSheet(onDismissRequest = {}, onBlockedDismiss = {}) {
        RoomLostContent(state, modifier)
    }
}

/** the body of the sheet on its own, a screenshot test cannot see the sheet window */
@Composable
fun RoomLostContent(
    state: RoomLostState,
    modifier: Modifier = Modifier,
) {
    AppSheetColumn(modifier) {
        SectionOverline(text = state.campaignName.orEmpty(), style = OverlineStyle.Section)
        Text(
            text = stringResource(Res.string.sync_unavailable_title),
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = AppFontSize.SheetTitle, lineHeight = 31.sp),
            color = AppPalette.TextHeading,
        )
        Text(
            text = stringResource(Res.string.sync_unavailable_text),
            style = MaterialTheme.typography.bodyMedium,
            color = AppPalette.TextDescription,
        )
        AppButton(
            text = stringResource(Res.string.sync_close),
            onClick = { state.eventSink(RoomLostEvent.Closed) },
            modifier = Modifier.fillMaxWidth(),
            variant = ButtonVariant.Solid,
            size = ButtonSize.Large,
        )
    }
}

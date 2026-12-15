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
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_lost_delete
import incadent.shared.generated.resources.room_lost_delete_back
import incadent.shared.generated.resources.room_lost_delete_confirm
import incadent.shared.generated.resources.room_lost_delete_text
import incadent.shared.generated.resources.room_lost_delete_title
import incadent.shared.generated.resources.room_lost_keep
import incadent.shared.generated.resources.room_lost_text
import incadent.shared.generated.resources.sync_unavailable_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** the sheet of a lost room, it waits for an answer so it cannot be swiped past */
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
    val name = state.campaignName.orEmpty()
    AppSheetColumn(modifier) {
        SectionOverline(text = name, style = OverlineStyle.Section)
        Text(
            text =
                if (state.confirmingDelete) {
                    stringResource(Res.string.room_lost_delete_title, name)
                } else {
                    stringResource(Res.string.sync_unavailable_title)
                },
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = AppFontSize.SheetTitle, lineHeight = 31.sp),
            color = AppPalette.TextHeading,
        )
        Text(
            text =
                stringResource(
                    if (state.confirmingDelete) Res.string.room_lost_delete_text else Res.string.room_lost_text,
                ),
            style = MaterialTheme.typography.bodyMedium,
            color = AppPalette.TextDescription,
        )
        if (state.confirmingDelete) {
            LostButton(Res.string.room_lost_delete_confirm, ButtonVariant.Solid, ButtonTone.Maroon) {
                state.eventSink(RoomLostEvent.DeleteConfirmed)
            }
            LostButton(Res.string.room_lost_delete_back, ButtonVariant.Ghost) {
                state.eventSink(RoomLostEvent.DeleteCancelled)
            }
        } else {
            LostButton(Res.string.room_lost_keep, ButtonVariant.Solid) { state.eventSink(RoomLostEvent.KeepClicked) }
            LostButton(Res.string.room_lost_delete, ButtonVariant.Ghost, ButtonTone.Maroon) {
                state.eventSink(RoomLostEvent.DeleteClicked)
            }
        }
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
    )
}

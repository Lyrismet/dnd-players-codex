package com.lyrismet.incadent.feature.combat.presentation.summary

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.share.PictureShare
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.share_image_fight_overline
import incadent.shared.generated.resources.share_image_fight_title
import org.jetbrains.compose.resources.stringResource

/** [sending] is set while the picture is on its way to the system share sheet */
@Immutable
data class CombatPictureSheetState(
    val picture: CombatPicture,
    val sending: Boolean = false,
)

sealed interface CombatPictureEvent {
    data object SendClicked : CombatPictureEvent

    /** the system share sheet has been shown, or the picture could not be made */
    data object Shared : CombatPictureEvent

    data object Dismissed : CombatPictureEvent
}

/** the sheet before the results of a fight go out as a picture */
@Composable
fun CombatPictureSheet(
    state: CombatPictureSheetState,
    onEvent: (CombatPictureEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppBottomSheet(onDismissRequest = { onEvent(CombatPictureEvent.Dismissed) }) {
        AppSheetColumn(modifier = modifier, spacing = 12.dp, scroll = true, header = {
            AppSheetHeader(
                overline = stringResource(Res.string.share_image_fight_overline, state.picture.card.title),
                title = stringResource(Res.string.share_image_fight_title),
                onClose = { onEvent(CombatPictureEvent.Dismissed) },
            )
        }) {
            PictureShare(
                sending = state.sending,
                onSend = { onEvent(CombatPictureEvent.SendClicked) },
                onDone = { onEvent(CombatPictureEvent.Shared) },
            ) { layer, frame -> CombatPictureFrame(state.picture, layer, frame) }
        }
    }
}

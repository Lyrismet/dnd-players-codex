package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppNoticeBar
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_copy_banner
import incadent.shared.generated.resources.room_copy_export
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** the maroon notice of a read-only copy with the days it has left and its export */
@Composable
fun RoomCopyUi(
    state: RoomCopyState,
    modifier: Modifier = Modifier,
) {
    val days = state.daysLeft ?: return
    RoomNoticeBar(
        color = AppPalette.Maroon,
        text = pluralStringResource(Res.plurals.room_copy_banner, days, days),
        action = stringResource(Res.string.room_copy_export),
        onClick = { state.eventSink(RoomCopyEvent.ExportClicked) },
        modifier = modifier,
    )
}

/** a coloured notice of a room with one tinted action at its end */
@Composable
internal fun RoomNoticeBar(
    color: Color,
    text: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppNoticeBar(color, modifier) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = AppPalette.TextPrimary,
        )
        AppButton(text = action, onClick = onClick, variant = ButtonVariant.Tinted)
    }
}

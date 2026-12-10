package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountEvent
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountSheet
import com.lyrismet.incadent.feature.campaign.presentation.account.SignInContent

internal const val CODE_HALF = 3

/** the open room sheet over the screen, a sheet that is making or checking something cannot be swiped away */
@Composable
fun RoomSheets(
    sheet: RoomSheet,
    onEvent: (RoomEvent) -> Unit,
) {
    AppBottomSheet(
        onDismissRequest = { onEvent(RoomEvent.Dismissed) },
        onBlockedDismiss = if (sheet.holdsOpen) ({}) else null,
    ) {
        RoomSheetContent(sheet, onEvent)
    }
}

/** the body of a room sheet on its own, a screenshot test cannot see the sheet window */
@Composable
fun RoomSheetContent(
    sheet: RoomSheet,
    onEvent: (RoomEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (sheet) {
        is RoomSheet.SignIn ->
            SignInContent(AccountSheet.SignIn(sheet.busy, sheet.failed), modifier = modifier, onEvent = { event ->
                when (event) {
                    AccountEvent.SignInClicked -> onEvent(RoomEvent.SignInClicked)
                    AccountEvent.Dismissed -> onEvent(RoomEvent.Dismissed)
                    else -> Unit
                }
            })
        is RoomSheet.Create -> CreateContent(sheet, onEvent, modifier)
        is RoomSheet.Created -> CreatedContent(sheet, onEvent, modifier)
        is RoomSheet.Join -> JoinContent(sheet, onEvent, modifier)
        is RoomSheet.Joined -> JoinedContent(sheet, onEvent, modifier)
        is RoomSheet.Character -> CharacterContent(sheet, onEvent, modifier)
    }
}

@Composable
internal fun RoomNote(
    text: String,
    framed: Boolean,
) {
    val frame =
        if (framed) {
            Modifier.appCard(AppShapes.Field, AppPalette.Azure.copy(alpha = 0.06f), AppPalette.Azure.copy(alpha = 0.3f))
        } else {
            Modifier
        }
    Row(
        modifier = Modifier.fillMaxWidth().then(frame).padding(if (framed) 12.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("ⓘ", color = AppPalette.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = text,
            color = AppPalette.TextSecondary,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = AppFontSize.CaptionPlus, lineHeight = 18.sp),
        )
    }
}

@Composable
internal fun ErrorLine(text: String) {
    Text(text = "! $text", style = MaterialTheme.typography.bodyMedium, color = AppPalette.MaroonBright)
}

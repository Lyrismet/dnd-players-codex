package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppSpacing
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppPopoverPanel
import com.lyrismet.incadent.core.designsystem.component.IconBadge
import com.lyrismet.incadent.core.designsystem.component.appCard
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_badge_left
import incadent.shared.generated.resources.room_badge_owner
import incadent.shared.generated.resources.room_badge_you
import incadent.shared.generated.resources.room_exclude_action
import incadent.shared.generated.resources.room_member_hidden
import incadent.shared.generated.resources.room_member_menu
import org.jetbrains.compose.resources.stringResource

private val MemberColors =
    listOf(
        AppPalette.WeakeningTitle,
        AppPalette.Azure,
        AppPalette.Warm,
        AppPalette.EmeraldBright,
        AppPalette.Parchment,
        AppPalette.StateGoldBright,
        AppPalette.VulnerabilityText,
        AppPalette.Slate,
    )
private const val LEFT_ALPHA = 0.6f

@Composable
internal fun MemberRow(
    member: RoomMemberRow,
    canExclude: Boolean,
    menuOpen: Boolean,
    onEvent: (RoomSheetEvent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().alpha(if (member.left) LEFT_ALPHA else 1f).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MemberInfo(member, Modifier.weight(1f))
        if (canExclude) {
            ExcludeMenu(member.uid, menuOpen, onEvent)
        }
    }
}

@Composable
internal fun MemberInfo(
    member: RoomMemberRow,
    modifier: Modifier = Modifier,
) {
    val color = if (member.left) AppPalette.TextSecondary else MemberColors[member.color % MemberColors.size]
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(size = 36.dp, background = color.copy(alpha = 0.14f), border = color) {
            Text(member.name.take(1).uppercase(), color = color, style = MaterialTheme.typography.labelLarge)
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = member.name,
                    modifier = Modifier.weight(1f, fill = false),
                    color = AppPalette.TextPrimary,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
                if (member.isMe) MemberBadge(stringResource(Res.string.room_badge_you), AppPalette.Gold)
                if (member.isOwner) {
                    MemberBadge(stringResource(Res.string.room_badge_owner), AppPalette.Gold, filled = true)
                }
                if (member.left) MemberBadge(stringResource(Res.string.room_badge_left), AppPalette.TextSecondary)
            }
            val line = if (member.hidden) stringResource(Res.string.room_member_hidden) else member.character
            if (line != null) {
                Text(
                    text = line,
                    modifier = Modifier.padding(top = AppSpacing.TitleDescription),
                    color = AppPalette.TextSecondary,
                    style = AppText.description,
                    fontStyle = if (member.hidden) FontStyle.Italic else FontStyle.Normal,
                )
            }
        }
    }
}

@Composable
private fun MemberBadge(
    text: String,
    color: Color,
    filled: Boolean = false,
) {
    Text(
        text = text.uppercase(),
        modifier =
            Modifier
                .appCard(
                    shape = AppShapes.Badge,
                    background = if (filled) color else Color.Transparent,
                    border = color.copy(alpha = if (filled) 1f else 0.5f),
                ).padding(horizontal = 5.dp, vertical = 1.dp),
        color = if (filled) AppPalette.Background else color,
        style =
            MaterialTheme.typography.labelSmall.copy(fontSize = AppFontSize.Tiny, fontWeight = FontWeight.Bold),
        maxLines = 1,
    )
}

@Composable
private fun ExcludeMenu(
    uid: String,
    open: Boolean,
    onEvent: (RoomSheetEvent) -> Unit,
) {
    val description = stringResource(Res.string.room_member_menu)
    Box {
        Text(
            text = "⋯",
            modifier =
                Modifier
                    .clip(AppShapes.Control)
                    .clickable { onEvent(RoomSheetEvent.MenuOpened(uid)) }
                    .semantics { contentDescription = description }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            color = AppPalette.TextDescription,
            style = MaterialTheme.typography.titleMedium,
        )
        if (open) {
            Popup(
                alignment = Alignment.TopEnd,
                onDismissRequest = { onEvent(RoomSheetEvent.MenuClosed) },
                properties = PopupProperties(focusable = true),
            ) {
                AppPopoverPanel {
                    Text(
                        text = stringResource(Res.string.room_exclude_action),
                        modifier =
                            Modifier
                                .clickable { onEvent(RoomSheetEvent.ExcludeClicked(uid)) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        color = AppPalette.MaroonBright,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

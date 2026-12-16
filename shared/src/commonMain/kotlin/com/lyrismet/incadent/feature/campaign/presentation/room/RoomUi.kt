package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppLoader
import com.lyrismet.incadent.core.designsystem.component.AppNoticeBar
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppTitleDescription
import com.lyrismet.incadent.core.designsystem.component.AppToggleCard
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.IconBadge
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.file.rememberTextSharing
import com.lyrismet.incadent.feature.campaign.domain.model.ROOM_MAX_MEMBERS
import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSectionOverline
import com.lyrismet.incadent.feature.campaign.presentation.sheet.SyncSign
import com.lyrismet.incadent.feature.campaign.presentation.sheet.alarmColor
import com.lyrismet.incadent.feature.campaign.presentation.sheet.syncTitle
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.error_action_failed
import incadent.shared.generated.resources.room_allow_edits
import incadent.shared.generated.resources.room_allow_edits_hint
import incadent.shared.generated.resources.room_code_expired
import incadent.shared.generated.resources.room_code_label
import incadent.shared.generated.resources.room_code_new
import incadent.shared.generated.resources.room_code_reset
import incadent.shared.generated.resources.room_code_share
import incadent.shared.generated.resources.room_delete
import incadent.shared.generated.resources.room_invite_full
import incadent.shared.generated.resources.room_invite_label
import incadent.shared.generated.resources.room_leave
import incadent.shared.generated.resources.room_members_title
import incadent.shared.generated.resources.room_my_settings
import incadent.shared.generated.resources.room_offline
import incadent.shared.generated.resources.room_share_text
import incadent.shared.generated.resources.room_sheet_overline
import incadent.shared.generated.resources.room_show_character
import incadent.shared.generated.resources.room_show_character_full_hint
import incadent.shared.generated.resources.room_signature_character
import incadent.shared.generated.resources.room_signature_character_none
import incadent.shared.generated.resources.room_signature_label
import incadent.shared.generated.resources.room_signature_player
import incadent.shared.generated.resources.sync_broken_text
import incadent.shared.generated.resources.sync_failed_text
import incadent.shared.generated.resources.sync_offline_text
import incadent.shared.generated.resources.sync_pending_text
import incadent.shared.generated.resources.sync_retry
import incadent.shared.generated.resources.sync_synced_text
import incadent.shared.generated.resources.sync_syncing_text
import incadent.shared.generated.resources.sync_unavailable_text
import org.jetbrains.compose.resources.stringResource

/** the room sheet with its confirmation over it */
@Composable
fun RoomUi(
    state: RoomState,
    modifier: Modifier = Modifier,
) {
    AppBottomSheet(
        onDismissRequest = { state.eventSink(RoomSheetEvent.Closed) },
        onBlockedDismiss = if (state.busy) ({}) else null,
    ) {
        RoomContent(state, modifier)
    }
    state.dialog?.let { RoomConfirmation(it, state) }
}

/** the body of the sheet on its own, a screenshot test cannot see the sheet window */
@Composable
fun RoomContent(
    state: RoomState,
    modifier: Modifier = Modifier,
) {
    val room = state.room
    AppSheetColumn(modifier, spacing = 10.dp, scroll = true, header = {
        AppSheetHeader(
            title = state.campaignName,
            overline =
                room?.let { stringResource(Res.string.room_sheet_overline, it.memberCount, ROOM_MAX_MEMBERS) },
            onClose = { state.eventSink(RoomSheetEvent.Closed) },
        )
    }) {
        state.sync?.let { SyncLine(it, onRetry = { state.eventSink(RoomSheetEvent.RetryClicked) }) }
        state.error?.let {
            val text = if (it == RoomActionResult.OFFLINE) Res.string.room_offline else Res.string.error_action_failed
            ErrorLine(stringResource(text))
        }
        // a lost room will never load, so it gets no loader
        when {
            room != null -> RoomBody(room, state)
            state.sync != SyncStatus.Unavailable ->
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { AppLoader() }
        }
    }
}

// what the sign on the room mark means, only a failure has something to press
@Composable
private fun SyncLine(
    status: SyncStatus,
    onRetry: () -> Unit,
) {
    val alarm = status.alarmColor
    val text =
        stringResource(
            when (status) {
                SyncStatus.Synced -> Res.string.sync_synced_text
                SyncStatus.Syncing -> Res.string.sync_syncing_text
                SyncStatus.Offline -> Res.string.sync_offline_text
                is SyncStatus.Pending -> Res.string.sync_pending_text
                is SyncStatus.Failed -> if (status.refused) Res.string.sync_failed_text else Res.string.sync_broken_text
                SyncStatus.Unavailable -> Res.string.sync_unavailable_text
            },
        )
    // a status with nothing to worry about stays a quiet card
    AppNoticeBar(
        tint = alarm ?: AppPalette.TextSecondary,
        fillAlpha = if (alarm == null) 0.04f else 0.08f,
        borderAlpha = if (alarm == null) 0.2f else 0.35f,
    ) {
        SyncSign(status)
        AppTitleDescription(
            title = syncTitle(status),
            description = text,
            modifier = Modifier.weight(1f),
            titleStyle = MaterialTheme.typography.titleSmall,
            titleColor = AppPalette.TextHeading,
        )
        if (status is SyncStatus.Failed) {
            AppButton(text = stringResource(Res.string.sync_retry), onClick = onRetry, variant = ButtonVariant.Ghost)
        }
    }
}

@Composable
private fun ColumnScope.RoomBody(
    room: RoomView,
    state: RoomState,
) {
    room.invite?.let { InviteCard(it, state.eventSink) }
    CampaignSectionOverline(stringResource(Res.string.room_members_title), AppPalette.TextSecondary, 8.dp)
    Column {
        room.members.forEach { member ->
            AppDivider()
            MemberRow(
                member = member,
                canExclude = room.isOwner && !member.isMe && !member.left,
                menuOpen = state.menuFor == member.uid,
                onEvent = state.eventSink,
            )
        }
    }
    room.settings?.let { MySettings(it, state.eventSink) }
    val leaving = !room.isOwner
    AppButton(
        text = stringResource(if (leaving) Res.string.room_leave else Res.string.room_delete),
        onClick = {
            state.eventSink(if (leaving) RoomSheetEvent.LeaveClicked else RoomSheetEvent.DeleteClicked)
        },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        tone = ButtonTone.Maroon,
        variant = ButtonVariant.Ghost,
        size = ButtonSize.Large,
        enabled = !state.busy,
    )
}

@Composable
private fun InviteCard(
    invite: InviteView,
    onEvent: (RoomSheetEvent) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(AppShapes.Card, AppPalette.Background, AppPalette.BorderSubtle)
                .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FormFieldLabel(
            text =
                stringResource(
                    if (invite == InviteView.Full) Res.string.room_invite_label else Res.string.room_code_label,
                ),
            color = AppPalette.TextSecondary,
            fontSize = AppFontSize.Caption,
        )
        when (invite) {
            InviteView.Full -> {
                AppNoticeBar(AppPalette.Wound, fillAlpha = 0.07f, borderAlpha = 0.32f) {
                    IconBadge(size = 18.dp, background = AppPalette.Wound, border = AppPalette.Wound) {
                        Text("!", color = AppPalette.Background, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        text = stringResource(Res.string.room_invite_full, ROOM_MAX_MEMBERS),
                        color = AppPalette.Wound,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            is InviteView.Code -> LiveCode(invite, onEvent)
            is InviteView.Expired -> {
                CodeText(invite.code, struck = true)
                Text(
                    text = stringResource(Res.string.room_code_expired),
                    color = AppPalette.Wound,
                    style = MaterialTheme.typography.bodySmall,
                )
                AppButton(
                    text = stringResource(Res.string.room_code_new),
                    onClick = { onEvent(RoomSheetEvent.NewCodeClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Solid,
                    size = ButtonSize.Large,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.LiveCode(
    invite: InviteView.Code,
    onEvent: (RoomSheetEvent) -> Unit,
) {
    @Suppress("DEPRECATION") // ClipEntry has no common text factory, AppCopyButton does the same
    val clipboard = LocalClipboardManager.current
    val share = rememberTextSharing()
    val shareText = stringResource(Res.string.room_share_text, invite.code)
    Column {
        CodeText(invite.code)
        CodeDays(invite.daysLeft)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CopyCodeButton({ clipboard.setText(AnnotatedString(invite.code)) }, Modifier.weight(1f))
        AppButton(
            text = stringResource(Res.string.room_code_share),
            onClick = { share(shareText) },
            modifier = Modifier.weight(1f),
            variant = ButtonVariant.Solid,
            size = ButtonSize.Large,
        )
    }
    // needed rarely, so it is a quiet link rather than a third button
    RoomQuietLink(stringResource(Res.string.room_code_reset)) { onEvent(RoomSheetEvent.ResetClicked) }
}

/** an underlined centred link for the rare way out of a room sheet */
@Composable
internal fun ColumnScope.RoomQuietLink(
    text: String,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        modifier =
            Modifier
                .align(Alignment.CenterHorizontally)
                .clip(AppShapes.Control)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        color = AppPalette.TextDescription,
        style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
    )
}

@Composable
private fun ColumnScope.MySettings(
    settings: MyRoomSettings,
    onEvent: (RoomSheetEvent) -> Unit,
) {
    fun change(
        setting: RoomSetting,
        on: Boolean,
    ) = onEvent(RoomSheetEvent.SettingChanged(setting, on))
    CampaignSectionOverline(stringResource(Res.string.room_my_settings), AppPalette.TextSecondary, 8.dp)
    // there is nothing to show or hide until the player has a character
    settings.characterName?.let { name ->
        AppToggleCard(
            title = stringResource(Res.string.room_show_character, name),
            hint = stringResource(Res.string.room_show_character_full_hint),
            checked = settings.showCharacter,
            onToggle = { change(RoomSetting.SHOW_CHARACTER, !settings.showCharacter) },
        )
    }
    AppToggleCard(
        title = stringResource(Res.string.room_allow_edits),
        hint = stringResource(Res.string.room_allow_edits_hint),
        checked = settings.allowEdits,
        onToggle = { change(RoomSetting.ALLOW_EDITS, !settings.allowEdits) },
    )
    Text(
        text = stringResource(Res.string.room_signature_label),
        modifier = Modifier.padding(start = 4.dp),
        color = AppPalette.TextDescription,
        style = MaterialTheme.typography.bodySmall,
    )
    val character =
        settings.characterName?.let { stringResource(Res.string.room_signature_character, it) }
            ?: stringResource(Res.string.room_signature_character_none)
    AppSegmentedTabs(
        tabs =
            listOf(
                SegmentedTab(false, stringResource(Res.string.room_signature_player, settings.playerName)),
                SegmentedTab(true, character),
            ),
        selected = settings.signByCharacter,
        // nothing to sign with until there is a character
        onSelect = { if (!it || settings.characterName != null) change(RoomSetting.SIGN_BY_CHARACTER, it) },
        itemHeight = 40.dp,
    )
}

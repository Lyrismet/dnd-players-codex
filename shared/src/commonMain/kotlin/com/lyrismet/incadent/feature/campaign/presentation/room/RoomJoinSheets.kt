package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppChevron
import com.lyrismet.incadent.core.designsystem.component.AppCodeCells
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppTitleSubtitle
import com.lyrismet.incadent.core.designsystem.component.AppToggleCard
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.FormNumberField
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.FormTextField
import com.lyrismet.incadent.core.designsystem.component.PeopleIcon
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.feature.campaign.domain.room.ROOM_CODE_LENGTH
import com.lyrismet.incadent.feature.campaign.domain.room.roomCodeIn
import com.lyrismet.incadent.feature.codex.domain.model.PartyStatRanges
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_character_class
import incadent.shared.generated.resources.room_character_create
import incadent.shared.generated.resources.room_character_create_hint
import incadent.shared.generated.resources.room_character_hp
import incadent.shared.generated.resources.room_character_later
import incadent.shared.generated.resources.room_character_level
import incadent.shared.generated.resources.room_character_name
import incadent.shared.generated.resources.room_character_race
import incadent.shared.generated.resources.room_character_save
import incadent.shared.generated.resources.room_character_text_alone
import incadent.shared.generated.resources.room_character_text_others
import incadent.shared.generated.resources.room_character_title
import incadent.shared.generated.resources.room_join_button
import incadent.shared.generated.resources.room_join_checking
import incadent.shared.generated.resources.room_join_full
import incadent.shared.generated.resources.room_join_not_found
import incadent.shared.generated.resources.room_join_retry
import incadent.shared.generated.resources.room_join_title
import incadent.shared.generated.resources.room_joined_alone
import incadent.shared.generated.resources.room_joined_members
import incadent.shared.generated.resources.room_joined_overline
import incadent.shared.generated.resources.room_offline
import incadent.shared.generated.resources.room_open_campaign
import incadent.shared.generated.resources.room_section_title
import incadent.shared.generated.resources.room_show_character
import incadent.shared.generated.resources.room_show_character_hint
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun JoinContent(
    sheet: RoomSheet.Join,
    onEvent: (RoomEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION") // ClipEntry has no common text factory, AppCopyButton does the same
    val clipboard = LocalClipboardManager.current
    val sink by rememberUpdatedState(onEvent)
    // a code a friend sent is usually on the clipboard already
    LaunchedEffect(Unit) {
        if (sheet.code.isEmpty()) {
            clipboard
                .getText()
                ?.text
                ?.let(::roomCodeIn)
                ?.let { sink(RoomEvent.CodeChanged(it)) }
        }
    }
    AppSheetColumn(modifier, spacing = 14.dp, header = {
        AppSheetHeader(
            title = stringResource(Res.string.room_join_title),
            overline = stringResource(Res.string.room_section_title),
            onClose = { onEvent(RoomEvent.Dismissed) },
        )
    }) {
        val checking = sheet.status == JoinStatus.CHECKING
        AppCodeCells(
            code = sheet.code,
            length = ROOM_CODE_LENGTH,
            onChange = { onEvent(RoomEvent.CodeChanged(it)) },
            dividerAfter = CODE_HALF,
            enabled = !checking,
            error = sheet.status == JoinStatus.NOT_FOUND || sheet.status == JoinStatus.FULL,
            onDone = { onEvent(RoomEvent.JoinConfirmed) },
        )
        when (sheet.status) {
            JoinStatus.NOT_FOUND -> ErrorLine(stringResource(Res.string.room_join_not_found))
            JoinStatus.FULL -> ErrorLine(stringResource(Res.string.room_join_full))
            JoinStatus.OFFLINE -> ErrorLine(stringResource(Res.string.room_offline))
            JoinStatus.TYPING, JoinStatus.CHECKING -> Unit
        }
        val label =
            when (sheet.status) {
                JoinStatus.CHECKING -> Res.string.room_join_checking
                JoinStatus.OFFLINE -> Res.string.room_join_retry
                else -> Res.string.room_join_button
            }
        FormPrimaryButton(
            text = stringResource(label),
            onClick = { onEvent(RoomEvent.JoinConfirmed) },
            enabled = sheet.canJoin,
        )
    }
}

@Composable
internal fun JoinedContent(
    sheet: RoomSheet.Joined,
    onEvent: (RoomEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppSheetColumn(modifier, spacing = 14.dp, header = {
        AppSheetHeader(
            title = sheet.name,
            overline = stringResource(Res.string.room_joined_overline),
            onClose = { onEvent(RoomEvent.Dismissed) },
        )
    }) {
        MembersLine(sheet.others)
        ShowCharacterCard(sheet.showCharacter, onEvent)
        FormPrimaryButton(
            text = stringResource(Res.string.room_open_campaign),
            onClick = { onEvent(RoomEvent.OpenJoinedClicked) },
        )
    }
}

@Composable
internal fun CharacterContent(
    sheet: RoomSheet.Character,
    onEvent: (RoomEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val intro =
        if (sheet.others.isEmpty()) {
            stringResource(Res.string.room_character_text_alone)
        } else {
            stringResource(Res.string.room_character_text_others, sheet.others.joinToString(", "))
        }
    AppSheetColumn(modifier, spacing = 12.dp, scroll = true, header = {
        AppSheetHeader(
            title = stringResource(Res.string.room_character_title),
            overline = sheet.name,
            intro = intro,
            onClose = { onEvent(RoomEvent.Dismissed) },
        )
    }) {
        val form = sheet.form
        if (form == null) {
            CreateCharacterRow { onEvent(RoomEvent.CharacterCreateClicked) }
            ShowCharacterCard(sheet.showCharacter, onEvent)
        } else {
            CharacterFields(form) { onEvent(RoomEvent.CharacterChanged(it)) }
            FormPrimaryButton(
                text = stringResource(Res.string.room_character_save),
                onClick = { onEvent(RoomEvent.CharacterSaved) },
                enabled = form.canSave,
            )
        }
        AppButton(
            text = stringResource(Res.string.room_character_later),
            onClick = { onEvent(RoomEvent.CharacterLater) },
            modifier = Modifier.fillMaxWidth(),
            tone = ButtonTone.Neutral,
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Large,
        )
    }
}

@Composable
private fun ColumnScope.CharacterFields(
    form: CharacterForm,
    onChange: (CharacterForm) -> Unit,
) {
    FormTextField(
        label = stringResource(Res.string.room_character_name),
        value = form.name,
        onChange = { onChange(form.copy(name = it)) },
        required = true,
    )
    FormTextField(
        label = stringResource(Res.string.room_character_class),
        value = form.characterClass,
        onChange = { onChange(form.copy(characterClass = it)) },
    )
    FormTextField(
        label = stringResource(Res.string.room_character_race),
        value = form.race,
        onChange = { onChange(form.copy(race = it)) },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FormNumberField(
            label = stringResource(Res.string.room_character_level),
            value = form.level,
            range = PartyStatRanges.level,
            onChange = { onChange(form.copy(level = it)) },
            modifier = Modifier.weight(1f),
        )
        FormNumberField(
            label = stringResource(Res.string.room_character_hp),
            value = form.hpMax,
            range = PartyStatRanges.hpMax,
            onChange = { onChange(form.copy(hpMax = it)) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CreateCharacterRow(onClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(
                    shape = AppShapes.Field,
                    background = AppPalette.Gold.copy(alpha = 0.07f),
                    border = AppPalette.Gold.copy(alpha = 0.5f),
                    onClick = onClick,
                ).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppTitleSubtitle(
            title = stringResource(Res.string.room_character_create),
            subtitle = stringResource(Res.string.room_character_create_hint),
            modifier = Modifier.weight(1f),
            titleColor = AppPalette.TextHeading,
            maxLines = 2,
        )
        AppChevron()
    }
}

@Composable
private fun ShowCharacterCard(
    checked: Boolean,
    onEvent: (RoomEvent) -> Unit,
) {
    AppToggleCard(
        title = stringResource(Res.string.room_show_character),
        hint = stringResource(Res.string.room_show_character_hint),
        checked = checked,
        onToggle = { onEvent(RoomEvent.ShowCharacterToggled) },
    )
}

@Composable
private fun MembersLine(others: List<String>) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(PeopleIcon, contentDescription = null, tint = AppPalette.Azure, modifier = Modifier.size(16.dp))
        Text(
            text =
                if (others.isEmpty()) {
                    stringResource(Res.string.room_joined_alone)
                } else {
                    stringResource(Res.string.room_joined_members, others.joinToString(", "))
                },
            style = MaterialTheme.typography.bodyMedium,
            color = AppPalette.TextDescription,
        )
    }
}

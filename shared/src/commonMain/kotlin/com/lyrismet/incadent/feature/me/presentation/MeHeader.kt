package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.StatusColor
import com.lyrismet.incadent.core.designsystem.component.AppPhotoSlot
import com.lyrismet.incadent.core.designsystem.component.PhotoSlotActions
import com.lyrismet.incadent.core.designsystem.component.PortraitBadge
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.file.rememberFilePicker
import com.lyrismet.incadent.feature.me.presentation.vitals.characterLine
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.me_fallen_line
import incadent.shared.generated.resources.me_import_character
import incadent.shared.generated.resources.me_menu_description
import incadent.shared.generated.resources.me_menu_edit
import incadent.shared.generated.resources.me_menu_fill
import incadent.shared.generated.resources.me_menu_level_up
import incadent.shared.generated.resources.me_menu_not_mine
import incadent.shared.generated.resources.me_menu_save_file
import incadent.shared.generated.resources.me_menu_spells_hide
import incadent.shared.generated.resources.me_menu_spells_show
import incadent.shared.generated.resources.photo_kind_portrait
import org.jetbrains.compose.resources.stringResource

private val PartyBlue = StatusColor(AppPalette.Azure, AppPalette.Surface, AppPalette.PartyRowBorder)

@Composable
internal fun MeNameRow(
    character: MeCharacter,
    onEvent: (MeEvent) -> Unit,
) {
    // kept outside the menu, which closes before the picker answers
    val pickFile = rememberFilePicker { onEvent(MeEvent.ImportPicked(it)) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HeaderPortrait(character, onEvent)
            Column(Modifier.weight(1f)) {
                Text(
                    character.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppPalette.TextHeading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    characterLine(
                        character.race,
                        character.characterClass,
                        character.subclass,
                        character.level,
                        character.classes,
                    ),
                    style = AppText.footnote,
                    color = AppPalette.TextSecondary,
                )
            }
            MenuButton(character.menuOpen) { onEvent(MeEvent.MenuToggled) }
        }
        if (character.fallen) FallenNote()
        if (character.menuOpen) {
            MeMenu(character.readOnly, character.spellsHidden, character.canLevelUp) { action ->
                if (action == MenuAction.IMPORT) pickFile()
                onEvent(MeEvent.Menu(action))
            }
        }
    }
}

@Composable
private fun HeaderPortrait(
    character: MeCharacter,
    onEvent: (MeEvent) -> Unit,
) {
    AppPhotoSlot(
        photo = character.portrait,
        kind = stringResource(Res.string.photo_kind_portrait).uppercase(),
        title = character.name,
        monochrome = false,
        actions =
            if (character.readOnly) {
                null
            } else {
                PhotoSlotActions(
                    onPick = { onEvent(MeEvent.Portrait(PortraitEvent.Picked(it))) },
                    onCrop = { onEvent(MeEvent.Portrait(PortraitEvent.RecropRequested)) },
                    onDelete = { onEvent(MeEvent.Portrait(PortraitEvent.Removed)) },
                )
            },
        showEditHint = !character.readOnly,
    ) { onClick ->
        PortraitBadge(
            portrait = character.portrait,
            color = PartyBlue,
            size = 52.dp,
            shape = RoundedCornerShape(26.dp, 26.dp, 8.dp, 8.dp),
            modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ) {
            Text(
                character.name.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = AppPalette.Azure,
            )
        }
    }
}

@Composable
private fun MenuButton(
    open: Boolean,
    onClick: () -> Unit,
) {
    val description = stringResource(Res.string.me_menu_description)
    Box(
        modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (open) AppPalette.SurfaceElevated else AppPalette.Surface)
                .border(1.5.dp, if (open) AppPalette.GoldDim else AppPalette.BorderSubtle, CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text("⋯", color = AppPalette.TextMuted, fontSize = 16.sp)
    }
}

@Composable
private fun FallenNote() {
    Text(
        stringResource(Res.string.me_fallen_line),
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(
                    shape = AppShapes.Field,
                    background = AppPalette.DeadBackground,
                    border = AppPalette.BorderHover,
                ).padding(horizontal = 12.dp, vertical = 10.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = AppPalette.TextMuted,
    )
}

@Composable
internal fun MeMenu(
    readOnly: Boolean,
    spellsHidden: Boolean,
    canLevelUp: Boolean,
    onAction: (MenuAction) -> Unit,
) {
    val items =
        listOfNotNull(
            MenuAction.EDIT to Res.string.me_menu_edit,
            (MenuAction.LEVEL_UP to Res.string.me_menu_level_up).takeIf { canLevelUp },
            MenuAction.FILL to Res.string.me_menu_fill,
            MenuAction.TOGGLE_SPELLS to
                if (spellsHidden) Res.string.me_menu_spells_show else Res.string.me_menu_spells_hide,
            MenuAction.SAVE_TO_FILE to Res.string.me_menu_save_file,
            MenuAction.IMPORT to Res.string.me_import_character,
            MenuAction.NOT_MINE to Res.string.me_menu_not_mine,
        ).filter { (action) -> !readOnly || !action.writes }
    Column(Modifier.fillMaxWidth().appCard(background = AppPalette.SurfacePopover, border = AppPalette.BorderPopover)) {
        items.forEach { (action, title) ->
            MenuRow(
                stringResource(title),
                if (action == MenuAction.NOT_MINE) AppPalette.MaroonBright else AppPalette.TextPrimary,
            ) { onAction(action) }
        }
    }
}

@Composable
private fun MenuRow(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    Text(
        text,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(
                    min = 48.dp,
                ).clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 13.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = color,
    )
}

@Composable
internal fun Icon16(
    icon: ImageVector,
    tint: Color,
) {
    androidx.compose.material3.Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
}

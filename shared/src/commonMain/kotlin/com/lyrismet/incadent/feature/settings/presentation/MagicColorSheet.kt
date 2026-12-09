package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.MagicPreview
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.ListSectionHeader
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.palette
import com.lyrismet.incadent.core.preferences.MagicColor
import com.lyrismet.incadent.feature.me.presentation.spells.LevelTile
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.appearance_magic_arcana
import incadent.shared.generated.resources.appearance_magic_frost
import incadent.shared.generated.resources.appearance_magic_gold
import incadent.shared.generated.resources.appearance_magic_preview
import incadent.shared.generated.resources.appearance_magic_ruby
import incadent.shared.generated.resources.appearance_magic_silver
import incadent.shared.generated.resources.appearance_magic_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// three slot levels of the preview as level to free and total cells
private val PreviewLevels = listOf(Triple(1, 2, 4), Triple(2, 3, 3), Triple(3, 0, 2))

/** the magic colour picker - the level tiles above the swatches are drawn in the picked, not yet applied, colour */
@Composable
internal fun MagicColorSheet(
    picked: MagicColor,
    onPick: (MagicColor) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) { MagicColorPicker(picked, onPick, onApply, onDismiss) }
}

/** the sheet body on its own, a screenshot test cannot see the sheet window */
@Composable
internal fun MagicColorPicker(
    picked: MagicColor,
    onPick: (MagicColor) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    ColorPickerContent(
        title = stringResource(Res.string.appearance_magic_title),
        choices = MagicColor.entries.map { ColorChoice(it, it.palette.cell, stringResource(it.label)) },
        picked = picked,
        onPick = onPick,
        onApply = onApply,
        onDismiss = onDismiss,
    ) { MagicPreview(picked) { MagicPreviewCard() } }
}

@Composable
private fun MagicPreviewCard() {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(AppShapes.Card, AppPalette.Background, AppPalette.BorderSubtle)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ListSectionHeader(text = stringResource(Res.string.appearance_magic_preview))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PreviewLevels.forEach { (level, current, max) ->
                LevelTile(
                    level,
                    current,
                    max,
                    open = false,
                    clock = null,
                    cantripCount = 0,
                    onClick = null,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal val MagicColor.label: StringResource
    get() =
        when (this) {
            MagicColor.ARCANA -> Res.string.appearance_magic_arcana
            MagicColor.RUBY -> Res.string.appearance_magic_ruby
            MagicColor.FROST -> Res.string.appearance_magic_frost
            MagicColor.GOLD -> Res.string.appearance_magic_gold
            MagicColor.SILVER -> Res.string.appearance_magic_silver
        }

package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AccentPreview
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppCells
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppIconListRow
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.Dot
import com.lyrismet.incadent.core.designsystem.component.ScreenHeader
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.palette
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.MagicColor
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.appearance_accent_amethyst
import incadent.shared.generated.resources.appearance_accent_desc
import incadent.shared.generated.resources.appearance_accent_gold
import incadent.shared.generated.resources.appearance_accent_silver
import incadent.shared.generated.resources.appearance_accent_title
import incadent.shared.generated.resources.appearance_accent_turquoise
import incadent.shared.generated.resources.appearance_magic_desc
import incadent.shared.generated.resources.appearance_magic_title
import incadent.shared.generated.resources.appearance_preview_continue
import incadent.shared.generated.resources.appearance_preview_import
import incadent.shared.generated.resources.appearance_preview_new_session
import incadent.shared.generated.resources.appearance_preview_title
import incadent.shared.generated.resources.appearance_section
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppearanceSection(
    accent: AccentColor,
    magic: MagicColor,
    onAccentClick: () -> Unit,
    onMagicClick: () -> Unit,
) {
    SettingsGroup(overline = stringResource(Res.string.appearance_section), topSpacing = 12.dp) {
        AppIconListRow(
            title = stringResource(Res.string.appearance_accent_title),
            subtitle = stringResource(Res.string.appearance_accent_desc),
            value = stringResource(accent.label),
            onClick = onAccentClick,
        ) { Dot(size = 14.dp, color = accent.palette.main) }
        AppDivider()
        AppIconListRow(
            title = stringResource(Res.string.appearance_magic_title),
            subtitle = stringResource(Res.string.appearance_magic_desc),
            value = stringResource(magic.label),
            onClick = onMagicClick,
        ) { AppCells(total = 1, filled = 1) }
    }
}

/** the accent picker - the preview above the swatches is drawn in the picked, not yet applied, accent */
@Composable
internal fun AccentSheet(
    picked: AccentColor,
    campaignName: String,
    onPick: (AccentColor) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        ColorPickerContent(
            title = stringResource(Res.string.appearance_accent_title),
            choices = AccentColor.entries.map { ColorChoice(it, it.palette.main, stringResource(it.label)) },
            picked = picked,
            onPick = onPick,
            onApply = onApply,
            onDismiss = onDismiss,
        ) { AccentPreview(picked) { AccentPreviewCard(campaignName) } }
    }
}

@Composable
private fun AccentPreviewCard(campaignName: String) {
    Column(
        modifier = Modifier.fillMaxWidth().appCard(AppShapes.Card, AppPalette.Background, AppPalette.BorderSubtle),
    ) {
        ScreenHeader(
            overline = campaignName,
            title = stringResource(Res.string.appearance_preview_title),
            overlineTrailingContent = {
                AppButton(text = stringResource(Res.string.appearance_preview_new_session), onClick = {})
            },
        )
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppButton(
                text = stringResource(Res.string.appearance_preview_continue),
                onClick = {},
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.Solid,
                size = ButtonSize.Medium,
            )
            AppButton(
                text = stringResource(Res.string.appearance_preview_import),
                onClick = {},
                modifier = Modifier.weight(1f),
                tone = ButtonTone.Neutral,
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Medium,
            )
        }
    }
}

private val AccentColor.label: StringResource
    get() =
        when (this) {
            AccentColor.GOLD -> Res.string.appearance_accent_gold
            AccentColor.SILVER -> Res.string.appearance_accent_silver
            AccentColor.AMETHYST -> Res.string.appearance_accent_amethyst
            AccentColor.TURQUOISE -> Res.string.appearance_accent_turquoise
        }

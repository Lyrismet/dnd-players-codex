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
import com.lyrismet.incadent.core.designsystem.component.AppIconListRow
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.Dot
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.ScreenHeader
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.palette
import com.lyrismet.incadent.core.preferences.AccentColor
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.appearance_accent_amethyst
import incadent.shared.generated.resources.appearance_accent_desc
import incadent.shared.generated.resources.appearance_accent_gold
import incadent.shared.generated.resources.appearance_accent_silver
import incadent.shared.generated.resources.appearance_accent_title
import incadent.shared.generated.resources.appearance_accent_turquoise
import incadent.shared.generated.resources.appearance_apply
import incadent.shared.generated.resources.appearance_preview_continue
import incadent.shared.generated.resources.appearance_preview_import
import incadent.shared.generated.resources.appearance_preview_new_session
import incadent.shared.generated.resources.appearance_preview_title
import incadent.shared.generated.resources.appearance_section
import incadent.shared.generated.resources.appearance_sheet_overline
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppearanceSection(
    accent: AccentColor,
    onAccentClick: () -> Unit,
) {
    SettingsGroup(overline = stringResource(Res.string.appearance_section), topSpacing = 12.dp) {
        AppIconListRow(
            title = stringResource(Res.string.appearance_accent_title),
            subtitle = stringResource(Res.string.appearance_accent_desc),
            value = stringResource(accent.label),
            onClick = onAccentClick,
        ) { Dot(size = 14.dp, color = accent.palette.main) }
    }
}

/** the accent picker - the preview above the swatches is drawn in the picked, not yet applied, accent */
@Composable
internal fun AccentSheet(
    picked: AccentColor,
    campaignName: String,
    onPicked: (AccentColor) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        AppSheetColumn(spacing = 12.dp) {
            AppSheetHeader(
                overline = stringResource(Res.string.appearance_sheet_overline),
                title = stringResource(Res.string.appearance_accent_title),
                onClose = onDismiss,
            )
            AccentPreview(picked) { AccentPreviewCard(campaignName) }
            ColorChoiceRow(
                choices = AccentColor.entries.map { ColorChoice(it, it.palette.main, stringResource(it.label)) },
                selected = picked,
                onSelected = onPicked,
            )
            FormPrimaryButton(text = stringResource(Res.string.appearance_apply), onClick = onApply)
        }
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

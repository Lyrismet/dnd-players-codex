package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.Dot
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.appearance_apply
import incadent.shared.generated.resources.appearance_sheet_overline
import org.jetbrains.compose.resources.stringResource

/** one colour of a picker: what is stored, its swatch and its name */
internal class ColorChoice<T>(
    val value: T,
    val color: Color,
    val label: String,
)

/** a row of colour swatches with their names, the chosen one ringed in its own colour */
@Composable
internal fun <T> ColorChoiceRow(
    choices: List<ColorChoice<T>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().selectableGroup().padding(top = 6.dp, bottom = 2.dp)) {
        choices.forEach { choice ->
            val isSelected = choice.value == selected
            Column(
                modifier =
                    Modifier
                        .weight(
                            1f,
                        ).selectable(isSelected, role = Role.RadioButton) { onSelect(choice.value) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Dot(
                    size = 52.dp,
                    color = Color.Transparent,
                    borderColor = if (isSelected) choice.color else Color.Transparent,
                    borderWidth = 2.dp,
                ) {
                    Dot(size = 44.dp, color = choice.color, modifier = Modifier.align(Alignment.Center))
                }
                Text(
                    text = choice.label,
                    style = AppText.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) AppPalette.TextPrimary else AppPalette.TextSecondary,
                )
            }
        }
    }
}

/** an appearance colour picker sheet - [preview] above the swatches shows the picked, not yet applied, colour */
@Composable
internal fun <T> ColorPickerSheet(
    title: String,
    choices: List<ColorChoice<T>>,
    picked: T,
    onPick: (T) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    preview: @Composable () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        AppSheetColumn(spacing = 12.dp) {
            AppSheetHeader(
                overline = stringResource(Res.string.appearance_sheet_overline),
                title = title,
                onClose = onDismiss,
            )
            preview()
            ColorChoiceRow(choices = choices, selected = picked, onSelect = onPick)
            FormPrimaryButton(text = stringResource(Res.string.appearance_apply), onClick = onApply)
        }
    }
}

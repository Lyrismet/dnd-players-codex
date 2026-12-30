package com.lyrismet.incadent.feature.codex.presentation.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppRemoveButton
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppTextInput
import com.lyrismet.incadent.core.designsystem.component.AppTextInputStyle
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.feature.codex.domain.grouping.FactDraft
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_features_add
import incadent.shared.generated.resources.combat_features_facts
import incadent.shared.generated.resources.combat_features_field
import incadent.shared.generated.resources.combat_features_remove
import incadent.shared.generated.resources.combat_features_save
import incadent.shared.generated.resources.combat_features_shields_title
import incadent.shared.generated.resources.combat_features_title
import org.jetbrains.compose.resources.stringResource

/** what the sheet of the features shows and how it answers, the fight and the npc card fill it from their own data */
internal class FeaturesSheetActions(
    val onDraftChanged: (FactDraft) -> Unit,
    val onSave: () -> Unit,
    val onRemove: (String) -> Unit,
    val onShieldChange: (DamageType, DamageState) -> Unit,
    val onClose: () -> Unit,
)

/** the one sheet of the features of a creature, the facts with a field, the shields of every damage type, "Готово" */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun FeaturesBottomSheet(
    overline: String,
    // null leaves the facts editor out
    facts: List<String>?,
    draft: FactDraft,
    shields: Map<DamageType, DamageState>,
    actions: FeaturesSheetActions,
) {
    AppBottomSheet(onDismissRequest = actions.onClose) {
        AppSheetColumn(
            scroll = true,
            header = {
                AppSheetHeader(
                    overline = overline,
                    title = stringResource(Res.string.combat_features_title),
                    onClose = actions.onClose,
                )
            },
        ) {
            if (facts != null) FactsEditor(facts, draft, actions)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormFieldLabel(stringResource(Res.string.combat_features_shields_title).uppercase())
                VulnerabilityGridEditor(shields, actions.onShieldChange)
            }
        }
    }
}

/** the facts of a creature: a field that adds or rewrites one, the chips that open in it on a tap and go on their ✕ */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun FactsEditor(
    facts: List<String>,
    draft: FactDraft,
    actions: FeaturesSheetActions,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FormFieldLabel(stringResource(Res.string.combat_features_facts).uppercase())
        AppTextInput(
            value = draft.text,
            onValueChange = { actions.onDraftChanged(draft.copy(text = it)) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(Res.string.combat_features_field),
            style = AppTextInputStyle(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)),
            singleLine = false,
            focusRequester = focus,
            trailing = {
                val label =
                    if (draft.editing ==
                        null
                    ) {
                        Res.string.combat_features_add
                    } else {
                        Res.string.combat_features_save
                    }
                AddInFieldButton(stringResource(label), draft.text.isNotBlank(), actions.onSave)
            },
        )
        if (facts.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                facts.forEach { fact ->
                    EditableFactChip(
                        text = fact,
                        editing = fact == draft.editing,
                        onClick = {
                            actions.onDraftChanged(draft.tapped(fact))
                            if (fact != draft.editing) {
                                focus.requestFocus()
                                // a field that kept the focus does not bring a hidden keyboard back by itself
                                keyboard?.show()
                            }
                        },
                        onRemove = {
                            actions.onDraftChanged(draft.removed(fact))
                            actions.onRemove(fact)
                        },
                    )
                }
            }
        }
    }
}

/** a fact in the sheet, gold-edged while it is in the field */
@Composable
private fun EditableFactChip(
    text: String,
    editing: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val removeLabel = stringResource(Res.string.combat_features_remove)
    Row(
        modifier =
            Modifier
                .appCard(
                    shape = AppShapes.Card,
                    background = AppPalette.SurfaceElevated,
                    border = if (editing) AppPalette.Gold else AppPalette.Border,
                    onClick = onClick,
                ).padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = AppPalette.TextSecondary,
            fontSize = AppFontSize.Small,
            modifier = Modifier.weight(1f, fill = false).padding(vertical = 4.dp),
        )
        AppRemoveButton(onRemove, Modifier.semantics { contentDescription = removeLabel }, size = 32.dp)
    }
}

/** a short fact as a chip, a tap is optional */
@Composable
internal fun FeatureChip(
    text: String,
    onClick: (() -> Unit)? = null,
) {
    Text(
        text = text,
        color = AppPalette.TextSecondary,
        fontSize = AppFontSize.Small,
        modifier =
            Modifier
                .defaultMinSize(minHeight = 28.dp)
                .appCard(
                    shape = AppShapes.Card,
                    background = AppPalette.SurfaceElevated,
                    border = AppPalette.Border,
                    onClick = onClick,
                ).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** the "Добавить" or "Сохранить" inside the field, gold once there is something to add */
@Composable
private fun AddInFieldButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        color = if (enabled) AppPalette.Background else AppPalette.TextSecondary,
        fontSize = AppFontSize.Small,
        fontWeight = FontWeight.SemiBold,
        modifier =
            Modifier
                .padding(end = 8.dp)
                .appCard(
                    shape = AppShapes.Card,
                    background = if (enabled) AppPalette.Gold else AppPalette.SurfaceElevated,
                    border = null,
                    onClick = if (enabled) onClick else null,
                ).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

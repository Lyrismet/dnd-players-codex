package com.lyrismet.incadent.feature.codex.presentation.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.HoldFrame
import com.lyrismet.incadent.core.designsystem.component.HoldToEditField
import com.lyrismet.incadent.feature.codex.domain.grouping.withFact
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.entity_sheet_npc_facts_label
import incadent.shared.generated.resources.entity_sheet_species_facts_empty
import org.jetbrains.compose.resources.stringResource

/** what is known of the kind, a hold opens the sheet of the features and writes it to every one of the kind */
@Composable
internal fun SpeciesFactsSection(
    name: String,
    facts: List<String>,
    vulnerabilities: Map<DamageType, DamageState>,
    onFactsChanged: ((List<String>) -> Unit)?,
    onShieldChanged: ((DamageType, DamageState) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    if (open && onFactsChanged != null && onShieldChanged != null) {
        FeaturesBottomSheet(
            overline = name.uppercase(),
            facts = facts,
            text = text,
            shields = vulnerabilities,
            actions =
                FeaturesSheetActions(
                    onTextChanged = { text = it },
                    onAdd = {
                        onFactsChanged(facts.withFact(text))
                        text = ""
                    },
                    onRemove = { fact -> onFactsChanged(facts - fact) },
                    onShieldChanged = onShieldChanged,
                    onClose = {
                        open = false
                        text = ""
                    },
                ),
        )
    }
    if (onFactsChanged == null && facts.isEmpty()) return
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FormFieldLabel(
                text = stringResource(Res.string.entity_sheet_npc_facts_label).uppercase(),
                fontSize = AppFontSize.Caption,
            )
            if (facts.isEmpty()) {
                Text(
                    stringResource(Res.string.entity_sheet_species_facts_empty),
                    color = AppPalette.TextSecondary,
                    fontSize = AppFontSize.Body,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    facts.forEach { FeatureChip(it) }
                }
            }
        }
    }
    if (onFactsChanged == null) {
        content()
    } else {
        HoldToEditField(onHeld = { open = true }, frame = HoldFrame.Description, modifier = modifier, content = content)
    }
}

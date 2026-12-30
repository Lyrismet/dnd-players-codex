package com.lyrismet.incadent.feature.codex.presentation.summary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppLineHeight
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.HoldFrame
import com.lyrismet.incadent.core.designsystem.component.HoldToEditField
import com.lyrismet.incadent.core.format.EMPTY_VALUE_DASH
import com.lyrismet.incadent.feature.codex.domain.grouping.FactDraft
import com.lyrismet.incadent.feature.codex.domain.grouping.effectiveVulnerabilities
import com.lyrismet.incadent.feature.codex.domain.grouping.isInheritedVulnerability
import com.lyrismet.incadent.feature.codex.domain.grouping.nextOwnVulnerability
import com.lyrismet.incadent.feature.codex.domain.grouping.shields
import com.lyrismet.incadent.feature.codex.domain.grouping.stateOf
import com.lyrismet.incadent.feature.codex.domain.grouping.with
import com.lyrismet.incadent.feature.codex.domain.grouping.withFact
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.presentation.style.DamageTypeShield
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.entity_sheet_npc_facts_label
import incadent.shared.generated.resources.entity_sheet_npc_vulnerabilities_hint
import incadent.shared.generated.resources.entity_sheet_npc_vulnerabilities_hint_inherited
import incadent.shared.generated.resources.entity_sheet_npc_vulnerabilities_label
import incadent.shared.generated.resources.entity_sheet_npc_vulnerabilities_none
import incadent.shared.generated.resources.entity_sheet_npc_vulnerabilities_step
import incadent.shared.generated.resources.entity_sheet_npc_vulnerabilities_tip_inherited
import incadent.shared.generated.resources.entity_sheet_species_vulnerabilities_tip_format
import org.jetbrains.compose.resources.stringResource

private const val INHERITED_ALPHA = 0.6f
private val LABEL_WIDTH = 104.dp

private val ShieldOrder = listOf(DamageState.IMMUNITY, DamageState.RESISTANCE, DamageState.VULNERABILITY)

/** the "особенности" row of an npc card - its shields and facts, and with [onChange] a hold opens the shared sheet */
@Composable
internal fun NpcVulnerabilitySection(
    vulnerabilities: NpcVulnerabilities,
    onChange: ((DamageType, DamageState?) -> Unit)?,
    onEdit: ((Map<DamageType, DamageState>) -> Unit)?,
    modifier: Modifier = Modifier,
    onFactsChange: ((List<String>) -> Unit)? = null,
    withFacts: Boolean = true,
) {
    var before by remember { mutableStateOf<Map<DamageType, DamageState>?>(null) }
    var draft by remember { mutableStateOf(FactDraft()) }
    val opened = before
    if (opened != null && onChange != null) {
        val close: () -> Unit = {
            before = null
            draft = FactDraft()
            onEdit?.invoke(opened)
        }
        FeaturesBottomSheet(
            overline = vulnerabilities.name.uppercase(),
            facts = vulnerabilities.facts.takeIf { withFacts },
            draft = draft,
            shields =
                remember(
                    vulnerabilities,
                ) { effectiveVulnerabilities(vulnerabilities.fromSpecies, vulnerabilities.own) },
            actions =
                FeaturesSheetActions(
                    onDraftChanged = { draft = it },
                    onSave = {
                        onFactsChange?.invoke(vulnerabilities.facts.withFact(draft.text, draft.editing))
                        draft = FactDraft()
                    },
                    onRemove = { fact -> onFactsChange?.invoke(vulnerabilities.facts - fact) },
                    onShieldChange = onChange,
                    onClose = close,
                ),
        )
    }
    val rows: @Composable () -> Unit = { NpcVulnerabilityRows(vulnerabilities) }
    if (onChange == null) {
        Box(modifier = modifier.padding(horizontal = 14.dp, vertical = 4.dp)) { rows() }
    } else {
        HoldToEditField(
            onHold = { before = vulnerabilities.own },
            frame = HoldFrame.FactLine,
            modifier = modifier,
            content = rows,
        )
    }
}

@Composable
private fun NpcVulnerabilityRows(vulnerabilities: NpcVulnerabilities) {
    val marks =
        remember(vulnerabilities) {
            effectiveVulnerabilities(vulnerabilities.fromSpecies, vulnerabilities.own)
                .shields()
                .sortedBy { ShieldOrder.indexOf(it.second) }
        }
    var tipped by remember { mutableStateOf<DamageType?>(null) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (marks.isEmpty() && vulnerabilities.facts.isEmpty()) {
            RowLine(stringResource(Res.string.entity_sheet_npc_vulnerabilities_label), AppPalette.TextTertiary) {
                Text(
                    EMPTY_VALUE_DASH,
                    color = AppPalette.TextTertiary,
                    fontSize = AppFontSize.Medium,
                )
            }
        }
        if (marks.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                marks.forEach { (type, state) ->
                    val inherited = isInheritedVulnerability(vulnerabilities.fromSpecies, vulnerabilities.own, type)
                    VulnerabilityShield(
                        type = type,
                        state = state,
                        modifier =
                            Modifier
                                .alpha(if (inherited) INHERITED_ALPHA else 1f)
                                .clickable { tipped = if (tipped == type) null else type },
                    )
                }
            }
        }
        if (vulnerabilities.facts.isNotEmpty()) {
            // the facts take the whole width under their label, a long list does not squeeze into a column
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    stringResource(Res.string.entity_sheet_npc_facts_label),
                    color = AppPalette.TextSecondary,
                    maxLines = 1,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = AppFontSize.Body,
                    lineHeight = AppLineHeight.Row,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    vulnerabilities.facts.forEach { FeatureChip(it) }
                }
            }
        }
        tipped?.let { TipLine(it, vulnerabilities) }
    }
}

@Composable
private fun RowLine(
    label: String,
    color: Color,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.width(LABEL_WIDTH),
            color = color,
            maxLines = 1,
            fontWeight = FontWeight.SemiBold,
            fontSize = AppFontSize.Body,
            lineHeight = AppLineHeight.Row,
        )
        content()
    }
}

@Composable
private fun VulnerabilityShield(
    type: DamageType,
    state: DamageState?,
    modifier: Modifier = Modifier,
) {
    DamageTypeShield(
        type = type,
        state = state,
        modifier = modifier.heightIn(min = 34.dp).padding(horizontal = 5.dp, vertical = 4.dp),
    )
}

/** every damage type as a shield, a tap walks its state through the cycle and the hint says where the next one goes */
@Composable
internal fun NpcVulnerabilityEditor(
    vulnerabilities: NpcVulnerabilities,
    onChange: (DamageType, DamageState?) -> Unit,
    onDone: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var last by remember { mutableStateOf<DamageType?>(null) }
    val effective = effectiveVulnerabilities(vulnerabilities.fromSpecies, vulnerabilities.own)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FormFieldLabel(
                text = stringResource(Res.string.entity_sheet_npc_vulnerabilities_label).uppercase(),
                modifier = Modifier.weight(1f),
                fontSize = AppFontSize.Caption,
            )
            if (onDone != null) {
                VulnerabilityDoneButton(onClick = onDone)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DamageType.entries.forEach { type ->
                val inherited = isInheritedVulnerability(vulnerabilities.fromSpecies, vulnerabilities.own, type)
                val shown = effective.stateOf(type).takeIf { it != DamageState.NORMAL }
                VulnerabilityShield(
                    type = type,
                    state = shown,
                    modifier =
                        Modifier
                            .alpha(if (inherited) INHERITED_ALPHA else 1f)
                            .clickable {
                                last = type
                                onChange(
                                    type,
                                    nextOwnVulnerability(vulnerabilities.fromSpecies, vulnerabilities.own, type),
                                )
                            },
                )
            }
        }
        val tapped = last
        val hint = editorHint(vulnerabilities, tapped)
        Text(
            hint,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = AppFontSize.Caption),
            color = if (tapped == null) AppPalette.TextTertiary else AppPalette.GoldBright,
        )
    }
}

private fun DamageState.isShield() =
    this == DamageState.VULNERABILITY || this == DamageState.IMMUNITY || this == DamageState.RESISTANCE

/** before any tap how to use the shields, after one what that shield is now and what the next tap makes of it */
@Composable
private fun editorHint(
    vulnerabilities: NpcVulnerabilities,
    tapped: DamageType?,
): String {
    val species = vulnerabilities.fromSpecies
    if (tapped == null) {
        val base = stringResource(Res.string.entity_sheet_npc_vulnerabilities_hint)
        val name = vulnerabilities.speciesName?.takeIf { species.shields().isNotEmpty() }
        return if (name ==
            null
        ) {
            base
        } else {
            base + stringResource(Res.string.entity_sheet_npc_vulnerabilities_hint_inherited, name)
        }
    }
    val stateLabels = damageStateLabels()
    val none = stringResource(Res.string.entity_sheet_npc_vulnerabilities_none)
    val after = vulnerabilities.own.with(tapped, nextOwnVulnerability(species, vulnerabilities.own, tapped))

    fun wordOf(own: Map<DamageType, DamageState>) =
        effectiveVulnerabilities(species, own)
            .stateOf(tapped)
            .takeIf {
                it.isShield()
            }?.let { stateLabels.getValue(it).lowercase() }
            ?: none
    return stringResource(
        Res.string.entity_sheet_npc_vulnerabilities_step,
        damageTypeLabels().getValue(tapped),
        wordOf(vulnerabilities.own),
        wordOf(after),
    )
}

@Composable
private fun TipLine(
    type: DamageType,
    vulnerabilities: NpcVulnerabilities,
) {
    val stateLabels = damageStateLabels()
    val state = effectiveVulnerabilities(vulnerabilities.fromSpecies, vulnerabilities.own).stateOf(type)
    val from =
        vulnerabilities.speciesName?.takeIf {
            isInheritedVulnerability(vulnerabilities.fromSpecies, vulnerabilities.own, type)
        }
    val typeLabel = damageTypeLabels().getValue(type)
    val tip =
        if (from != null) {
            stringResource(
                Res.string.entity_sheet_npc_vulnerabilities_tip_inherited,
                typeLabel,
                stateLabels.getValue(state).lowercase(),
                from,
            )
        } else {
            stringResource(
                Res.string.entity_sheet_species_vulnerabilities_tip_format,
                typeLabel,
                stateLabels.getValue(state).lowercase(),
            )
        }
    VulnerabilityTip(tip, modifier = Modifier.padding(bottom = 6.dp))
}

package com.lyrismet.incadent.feature.codex.presentation.summary

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.format.orDash
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.presentation.quickedit.QuickEditField
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.entity_sheet_species_creature_type_label
import incadent.shared.generated.resources.entity_sheet_species_hp_label

@Composable
internal fun SpeciesSummaryBody(
    species: EntitySummaryItem.SpeciesSummary,
    actions: EntitySummarySheetActions,
) {
    val creatureType = speciesTypeLabels().of(species.type)
    val seen = speciesSeenCardLine(species.seenInSessions, species.fights)
    EntityHeader(
        emblem = species.emblem,
        title = species.name,
        subtitle = seen,
        quick = actions.quickEdit,
    )
    species.noteQuantity?.let { SpeciesNoteQuantityRow(it, actions.onSpeciesNoteQuantityStep) }
    EntityDescription(species.notes, species.descriptionSegments, actions)
    // the hit points are known from a fight or from the player, a dash until one of them says
    EntityFactsGrid(
        facts =
            listOf(
                FactRow(
                    Res.string.entity_sheet_species_creature_type_label,
                    FactValue.Text(creatureType),
                    QuickEditField.CREATURE_TYPE,
                ),
                FactRow(
                    Res.string.entity_sheet_species_hp_label,
                    FactValue.Text(
                        species.hitPoints?.toString() ?: species.hitRange?.approxText().orDash(),
                    ),
                    QuickEditField.HIT_POINTS,
                ),
            ),
        onEntityRefClicked = actions.onEntityRefClicked,
        quick = actions.quickEdit,
    )
    SpeciesVulnerabilitySection(
        vulnerabilities = species.vulnerabilities,
        onChange =
            actions.onSpeciesVulnerabilityChanged?.let { changed ->
                { type, state -> changed(species.ref.id, type, state) }
            },
    )
    SpeciesFactsSection(
        name = species.name,
        facts = species.facts,
        vulnerabilities = species.vulnerabilities,
        onFactsChanged = actions.onSpeciesFactsChanged?.let { changed -> { facts -> changed(species.ref.id, facts) } },
        onShieldChanged =
            actions.onSpeciesVulnerabilityChanged?.let { changed ->
                { type, state -> changed(species.ref.id, type, state.takeIf { it != DamageState.NORMAL }) }
            },
    )
    EntityRelatedNotesSection(species.name, species.relatedNotes, actions.onRelatedNoteClicked)
    EntityDeleteButton(species.ref, actions)
}

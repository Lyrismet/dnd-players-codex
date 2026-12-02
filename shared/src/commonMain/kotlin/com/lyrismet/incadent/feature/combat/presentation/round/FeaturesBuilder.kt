package com.lyrismet.incadent.feature.combat.presentation.round

import com.lyrismet.incadent.feature.codex.domain.grouping.shields
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.Species
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.Combatant

/** the facts a participant has: its species' and its record's when it has one, else the ones the fight keeps */
internal fun factsOf(
    member: Combatant,
    npc: Npc?,
    species: Species?,
): List<String> =
    if (species != null && member.sharesShieldsWithSpecies()) {
        (species.facts + (npc?.facts ?: member.facts)).distinct()
    } else {
        npc?.facts ?: member.facts
    }

/** what a fight learns of one of a species is the species', in the codex and for all of its kind */
internal fun Combatant.sharesShieldsWithSpecies(): Boolean = speciesId != null

internal fun featuresBlock(
    member: Combatant,
    npc: Npc?,
    species: Species?,
    effective: Map<DamageType, DamageState>,
): FeaturesBlock {
    val shields = effective.shields()
    val facts = factsOf(member, npc, species)
    return FeaturesBlock(
        shields = shields.take(FEATURE_SHIELDS_SHOWN).map { ShieldItem(it.first, it.second) },
        facts = facts.take(FEATURE_FACTS_SHOWN),
        onlyInFight = npc == null && !member.sharesShieldsWithSpecies(),
        cells = DamageType.entries.map { ShieldCell(it, effective[it]?.takeIf { s -> s != DamageState.NORMAL }) },
        hidden =
            (shields.size - FEATURE_SHIELDS_SHOWN).coerceAtLeast(0) +
                (facts.size - FEATURE_FACTS_SHOWN).coerceAtLeast(0),
    )
}

internal fun featuresSheet(
    draft: FeaturesDraft,
    member: Combatant,
    npc: Npc?,
    species: Species?,
    effective: Map<DamageType, DamageState>,
): FeaturesSheet =
    FeaturesSheet(
        name = member.name,
        onlyInFight = npc == null && !member.sharesShieldsWithSpecies(),
        facts = factsOf(member, npc, species),
        text = draft.text,
        canAdd = draft.text.isNotBlank(),
        shields = effective,
    )

internal fun featuresSheetFor(
    draft: FeaturesDraft?,
    combat: Combat,
    npcs: List<Npc>,
    speciesOf: Map<Long, Species>,
    resistances: Map<Long, Map<DamageType, DamageState>>,
): FeaturesSheet? =
    draft?.let { d ->
        combat.combatants.firstOrNull { it.id == d.memberId }?.let { member ->
            featuresSheet(
                d,
                member,
                npcs.firstOrNull { it.id == member.npcId },
                speciesOf[member.id],
                resistances[member.id].orEmpty(),
            )
        }
    }

package com.lyrismet.incadent.feature.session.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.lyrismet.incadent.feature.codex.domain.model.Item
import com.lyrismet.incadent.feature.codex.domain.model.Location
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.Quest
import com.lyrismet.incadent.feature.codex.domain.model.Species
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.combat.domain.repository.CombatFactsSource
import com.lyrismet.incadent.feature.combat.domain.results.CombatFacts

/** the codex records a session screen mentions, as the repositories hold them now */
internal data class SessionCodexLists(
    val npcs: List<Npc>,
    val locations: List<Location>,
    val quests: List<Quest>,
    val parties: List<PartyMember>,
    val species: List<Species>,
    val items: List<Item>,
    val facts: CombatFacts,
)

@Composable
internal fun collectSessionCodexLists(
    codex: CodexRepositories,
    combatFacts: CombatFactsSource,
): SessionCodexLists {
    val npcs by codex.npcRepository.observeAll().collectAsState(initial = emptyList())
    val locations by codex.locationRepository.observeAll().collectAsState(initial = emptyList())
    val quests by codex.questRepository.observeAll().collectAsState(initial = emptyList())
    val parties by remember { codex.partyRepository.observeAll() }.collectAsState(initial = emptyList())
    val species by codex.speciesRepository.observeAll().collectAsState(initial = emptyList())
    val items by codex.itemRepository.observeAll().collectAsState(initial = emptyList())
    val facts by combatFacts.observe().collectAsState(initial = CombatFacts.EMPTY)
    return SessionCodexLists(npcs, locations, quests, parties, species, items, facts)
}

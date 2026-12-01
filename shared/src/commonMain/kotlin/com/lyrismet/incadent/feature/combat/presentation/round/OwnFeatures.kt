package com.lyrismet.incadent.feature.combat.presentation.round

import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.repository.NpcRepository
import com.lyrismet.incadent.feature.codex.domain.repository.SpeciesRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.entityWriteLock
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import kotlinx.coroutines.sync.withLock

/** the shields and facts a participant has of its own, on the card of its record or else kept on the participant */
internal class OwnFeatures(
    private val npcRepository: NpcRepository,
    private val speciesRepository: SpeciesRepository,
    private val combatRepository: CombatRepository,
) {
    suspend fun shields(member: Combatant): Map<DamageType, DamageState> =
        member.npcId?.let { npcRepository.getVulnerabilities(it) } ?: member.vulnerabilities

    suspend fun writeShields(
        member: Combatant,
        shields: Map<DamageType, DamageState>,
    ) {
        val written =
            member.npcId?.let { id -> entityWriteLock.withLock { npcRepository.setVulnerabilities(id, shields) } }
        if (written != true) combatRepository.setOwnShields(member.id, shields)
    }

    /** the facts of its record, of its species when it has one, else the ones the fight keeps */
    suspend fun facts(member: Combatant): List<String> {
        val species = sharedSpecies(member)
        return when {
            species != null -> (species.facts + ownFacts(member)).distinct()
            else -> ownFacts(member)
        }
    }

    suspend fun writeFacts(
        member: Combatant,
        facts: List<String>,
    ) {
        val species = sharedSpecies(member)
        if (species != null) {
            entityWriteLock.withLock { speciesRepository.upsert(species.copy(facts = facts)) }
            if (ownFacts(member).isNotEmpty()) writeOwnFacts(member, emptyList())
            return
        }
        writeOwnFacts(member, facts)
    }

    private suspend fun ownFacts(member: Combatant): List<String> =
        member.npcId?.let { npcRepository.getById(it) }?.facts ?: member.facts

    private suspend fun writeOwnFacts(
        member: Combatant,
        facts: List<String>,
    ) {
        val written =
            member.npcId?.let { id ->
                entityWriteLock.withLock {
                    npcRepository.getById(id)?.also { npcRepository.upsert(it.copy(facts = facts)) }
                }
            }
        if (written == null) combatRepository.setOwnFacts(member.id, facts)
    }

    suspend fun sharedSpecies(member: Combatant) = member.speciesId?.let { speciesRepository.getById(it) }
}

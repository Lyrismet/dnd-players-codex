package com.lyrismet.incadent.feature.combat.presentation.round

import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.codex.data.NpcRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.SpeciesRepositoryImpl
import com.lyrismet.incadent.feature.codex.domain.model.CreatureType
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.Species
import com.lyrismet.incadent.feature.combat.data.CombatRepositoryImpl
import com.lyrismet.incadent.feature.combat.domain.damage.DamageTerm
import com.lyrismet.incadent.feature.combat.domain.damage.HitScale
import com.lyrismet.incadent.feature.combat.domain.damage.planHit
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.CombatStance
import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.persistence.TestDatabase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DefenseChoiceTest {
    private val db = TestDatabase()
    private val combats = CombatRepositoryImpl(db.database, db.current)
    private val npcs = NpcRepositoryImpl(db.database, db.current)
    private val species = SpeciesRepositoryImpl(db.database, db.current)

    @Test
    fun `a defense chosen on the fire part is written for fire only`() =
        runTest {
            val learner = VulnerabilityLearner(npcs, species, combats, UndoController(backgroundScope))
            val speciesId =
                species.upsert(
                    Species(0, "Пират", CreatureType.HUMANOID, mapOf(DamageType.POISON to DamageState.IMMUNITY)),
                )
            val pirate =
                Combatant(
                    id = 1,
                    name = "Пират I",
                    side = CombatSide.ENEMY,
                    npcId = null,
                    speciesId = speciesId,
                    partyMemberId = null,
                    enteredWhole = true,
                    state = CombatState.WHOLE,
                    joinedRound = 1,
                    deathSuccesses = 0,
                    deathFailures = 0,
                    stance = CombatStance.NEUTRAL,
                )

            learner.record(pirate, DamageType.FIRE, DamageState.RESISTANCE, UndoNote("", ""))

            val known = species.getById(speciesId)?.vulnerabilities.orEmpty()
            assertEquals(
                mapOf(DamageType.POISON to DamageState.IMMUNITY, DamageType.FIRE to DamageState.RESISTANCE),
                known,
            )
            val hit =
                planHit(listOf(DamageTerm(6, DamageType.FIRE), DamageTerm(6, DamageType.COLD)), HitScale.ONE, known)
            assertEquals(9, hit.total)
        }
}

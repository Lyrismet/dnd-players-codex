package com.lyrismet.incadent.feature.combat.domain.preparation

import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatEvent
import com.lyrismet.incadent.feature.combat.domain.model.CombatMark
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.model.CustomCondition
import com.lyrismet.incadent.feature.combat.domain.model.HitEffect
import com.lyrismet.incadent.feature.combat.domain.model.MarkKind
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime

internal class FakeCombatRepository : CombatRepository {
    private val combats = MutableStateFlow<List<Combat>>(emptyList())
    private var nextId = 1L

    fun get(id: Long): Combat = combats.value.first { it.id == id }

    override fun observeAll(): Flow<List<Combat>> = combats

    override fun observe(id: Long): Flow<Combat?> = combats.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun create(
        sessionNoteId: Long?,
        startedAt: LocalDateTime,
    ): Long {
        val id = nextId++
        combats.value +=
            Combat(id, sessionNoteId, CombatPhase.PREPARING, startedAt, 1, 0, null, emptyList(), emptyList())
        return id
    }

    override suspend fun createSimple(
        sessionNoteId: Long?,
        startedAt: LocalDateTime,
        member: Combatant,
        slotsStart: Int?,
    ): Long {
        val id = nextId++
        combats.value +=
            Combat(
                id,
                sessionNoteId,
                CombatPhase.ONGOING,
                startedAt,
                1,
                0,
                null,
                emptyList(),
                emptyList(),
                mode = CombatMode.SIMPLE,
                hpStart = member.hpCurrent,
                slotsStart = slotsStart,
            )
        addCombatant(id, member)
        return id
    }

    override suspend fun addCombatant(
        combatId: Long,
        combatant: Combatant,
    ): Long {
        val id = nextId++
        update(combatId) { it.copy(combatants = it.combatants + combatant.copy(id = id)) }
        return id
    }

    override suspend fun addEvent(
        combatId: Long,
        event: CombatEvent,
    ): Long {
        val id = nextId++
        update(combatId) { it.copy(events = it.events + event.copy(id = id)) }
        return id
    }

    override suspend fun removeEvent(eventId: Long) {
        combats.value = combats.value.map { c -> c.copy(events = c.events.filter { it.id != eventId }) }
    }

    override suspend fun removeCombatant(combatantId: Long) {
        // the blows it took go with it and the ones it dealt lose their source, like the foreign keys of the table
        combats.value =
            combats.value.map { c ->
                c.copy(
                    combatants = c.combatants.filter { it.id != combatantId },
                    events =
                        c.events
                            .filter { it.targetId != combatantId }
                            .map { if (it.sourceId == combatantId) it.copy(sourceId = null) else it },
                )
            }
    }

    override suspend fun setTempHp(
        combatantId: Long,
        tempHp: Int,
    ) {
        combats.value =
            combats.value.map { c ->
                c.copy(combatants = c.combatants.map { if (it.id == combatantId) it.copy(tempHp = tempHp) else it })
            }
    }

    override suspend fun linkNpc(
        combatantId: Long,
        npcId: Long?,
        name: String,
    ) {
        combats.value =
            combats.value.map { c ->
                c.copy(
                    combatants =
                        c.combatants.map {
                            if (it.id ==
                                combatantId
                            ) {
                                it.copy(npcId = npcId, name = name)
                            } else {
                                it
                            }
                        },
                )
            }
    }

    override suspend fun setLabel(
        combatantId: Long,
        name: String,
        isLabel: Boolean,
    ) {
        combats.value =
            combats.value.map { c ->
                c.copy(
                    combatants =
                        c.combatants.map {
                            if (it.id ==
                                combatantId
                            ) {
                                it.copy(name = name, isLabel = isLabel)
                            } else {
                                it
                            }
                        },
                )
            }
    }

    override suspend fun renameCombatant(
        combatantId: Long,
        name: String,
    ) {
        combats.value =
            combats.value.map { c ->
                c.copy(combatants = c.combatants.map { if (it.id == combatantId) it.copy(name = name) else it })
            }
    }

    override suspend fun setRole(
        combatantId: Long,
        role: String,
    ) {
        combats.value =
            combats.value.map { c ->
                c.copy(combatants = c.combatants.map { if (it.id == combatantId) it.copy(role = role) else it })
            }
    }

    override suspend fun start(
        combatId: Long,
        startedAt: LocalDateTime,
    ) = update(combatId) { it.copy(phase = CombatPhase.ONGOING, startedAt = startedAt, round = 1, turn = 0) }

    override suspend fun setTurn(
        combatId: Long,
        round: Int,
        turn: Int,
    ) = update(combatId) { it.copy(round = round, turn = turn) }

    override suspend fun updateCombatant(combatant: Combatant) {
        combats.value =
            combats.value.map { c ->
                c.copy(
                    combatants =
                        c.combatants.map {
                            if (it.id ==
                                combatant.id
                            ) {
                                combatant
                            } else {
                                it
                            }
                        },
                )
            }
    }

    override suspend fun setTurnOrder(
        combatantId: Long,
        order: Int?,
    ) {
        combats.value =
            combats.value.map { c ->
                c.copy(combatants = c.combatants.map { if (it.id == combatantId) it.copy(turnOrder = order) else it })
            }
    }

    override suspend fun setQueue(
        combatId: Long,
        round: Int,
        orders: Map<Long, Int?>,
        turn: Int,
    ) = update(combatId) { c ->
        c.copy(
            round = round,
            turn = turn,
            combatants = c.combatants.map { if (it.id in orders) it.copy(turnOrder = orders[it.id]) else it },
        )
    }

    override suspend fun clearTurnOrders(combatId: Long) =
        update(combatId) { c -> c.copy(combatants = c.combatants.map { it.copy(turnOrder = null) }) }

    override suspend fun updateTerm(
        eventId: Long,
        amount: Int,
        effect: HitEffect,
    ) {
        combats.value =
            combats.value.map { c ->
                c.copy(
                    events =
                        c.events.map {
                            if (it.id ==
                                eventId
                            ) {
                                it.copy(amount = amount, effect = effect)
                            } else {
                                it
                            }
                        },
                )
            }
    }

    override suspend fun addMark(
        combatantId: Long,
        kind: MarkKind,
        text: String,
        roundsLeft: Int?,
        startedRound: Int,
    ): Long {
        val id = nextId++
        val mark = CombatMark(id, combatantId, kind, text, roundsLeft, startedRound)
        combats.value =
            combats.value.map { c ->
                c.copy(
                    combatants =
                        c.combatants.map {
                            if (it.id != combatantId) {
                                it
                            } else {
                                it.copy(
                                    marks =
                                        it.marks.filter { m ->
                                            m.kind != kind || kind != MarkKind.CONCENTRATION
                                        } + mark,
                                )
                            }
                        },
                )
            }
        return id
    }

    override suspend fun removeMark(markId: Long) {
        combats.value =
            combats.value.map { c ->
                c.copy(combatants = c.combatants.map { it.copy(marks = it.marks.filter { m -> m.id != markId }) })
            }
    }

    private val customConditions = MutableStateFlow<List<CustomCondition>>(emptyList())

    override fun observeCustomConditions(): Flow<List<CustomCondition>> = customConditions

    override suspend fun addCustomCondition(name: String): Long {
        val id = nextId++
        customConditions.value += CustomCondition(id, name)
        return id
    }

    override suspend fun getOwnShields(combatantId: Long): Map<DamageType, DamageState>? =
        combats.value.firstNotNullOfOrNull { c -> c.combatants.firstOrNull { it.id == combatantId } }?.vulnerabilities

    override suspend fun setOwnShields(
        combatantId: Long,
        shields: Map<DamageType, DamageState>,
    ) = changeMember(combatantId) { it.copy(vulnerabilities = shields) }

    override suspend fun setOwnFacts(
        combatantId: Long,
        facts: List<String>,
    ) = changeMember(combatantId) { it.copy(facts = facts) }

    private fun changeMember(
        id: Long,
        change: (Combatant) -> Combatant,
    ) {
        combats.value =
            combats.value.map { c -> c.copy(combatants = c.combatants.map { if (it.id == id) change(it) else it }) }
    }

    override suspend fun attachToSession(
        combatId: Long,
        sessionNoteId: Long?,
    ) = update(combatId) { it.copy(sessionNoteId = sessionNoteId) }

    override suspend fun finish(
        combatId: Long,
        outcome: CombatOutcome?,
        finishedAt: LocalDateTime,
    ) = update(combatId) { it.copy(phase = CombatPhase.FINISHED, outcome = outcome, finishedAt = finishedAt) }

    override suspend fun reopen(
        combatId: Long,
        sessionNoteId: Long?,
    ) = update(combatId) {
        it.copy(phase = CombatPhase.ONGOING, outcome = null, finishedAt = null, sessionNoteId = sessionNoteId)
    }

    override suspend fun setOutcome(
        combatId: Long,
        outcome: CombatOutcome,
    ) = update(combatId) { it.copy(outcome = outcome) }

    override suspend fun delete(combatId: Long) {
        combats.value = combats.value.filter { it.id != combatId }
    }

    private fun update(
        combatId: Long,
        change: (Combat) -> Combat,
    ) {
        combats.value = combats.value.map { if (it.id == combatId) change(it) else it }
    }
}

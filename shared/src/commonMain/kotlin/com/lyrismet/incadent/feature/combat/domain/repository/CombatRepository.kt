package com.lyrismet.incadent.feature.combat.domain.repository

import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatEvent
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.model.CustomCondition
import com.lyrismet.incadent.feature.combat.domain.model.HitEffect
import com.lyrismet.incadent.feature.combat.domain.model.MarkKind
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime

@Suppress("TooManyFunctions")
interface CombatRepository {
    fun observeAll(): Flow<List<Combat>>

    fun observe(id: Long): Flow<Combat?>

    /** a new combat starts in preparation */
    suspend fun create(
        sessionNoteId: Long?,
        startedAt: LocalDateTime,
    ): Long

    /** a simple fight starts at once with [member] alone, its hit points and [slotsStart] are kept for the end */
    suspend fun createSimple(
        sessionNoteId: Long?,
        startedAt: LocalDateTime,
        member: Combatant,
        slotsStart: Int?,
    ): Long

    /** the id on [combatant] is ignored, the stored one is returned */
    suspend fun addCombatant(
        combatId: Long,
        combatant: Combatant,
    ): Long

    /** the id on [event] is ignored, the stored one is returned */
    suspend fun addEvent(
        combatId: Long,
        event: CombatEvent,
    ): Long

    /** takes back one event, what an undo of the change that told it does */
    suspend fun removeEvent(eventId: Long)

    suspend fun removeCombatant(combatantId: Long)

    suspend fun setTempHp(
        combatantId: Long,
        tempHp: Int,
    )

    /** the participant becomes the named npc, the species it was made of stays on it */
    suspend fun linkNpc(
        combatantId: Long,
        npcId: Long?,
        name: String,
    )

    /** names a participant for this fight only, or takes the label back with the name it had */
    suspend fun setLabel(
        combatantId: Long,
        name: String,
        isLabel: Boolean,
    )

    suspend fun renameCombatant(
        combatantId: Long,
        name: String,
    )

    /** the preparation is over, the fight starts at [startedAt] with the first participant to move */
    suspend fun start(
        combatId: Long,
        startedAt: LocalDateTime,
    )

    suspend fun setTurn(
        combatId: Long,
        round: Int,
        turn: Int,
    )

    /** writes every field a fight can change on [combatant], the sides and the sources stay as they were */
    suspend fun updateCombatant(combatant: Combatant)

    /** one blow or heal in one write, the changed participants and the events told of it, the ids of the events */
    suspend fun record(
        combatId: Long,
        members: List<Combatant>,
        events: List<CombatEvent>,
    ): List<Long> {
        members.forEach { updateCombatant(it) }
        return events.map { addEvent(combatId, it) }
    }

    /** takes back what [record] wrote, the events go and the participants are put back as they were */
    suspend fun unrecord(
        members: List<Combatant>,
        eventIds: List<Long>,
    ) {
        eventIds.forEach { removeEvent(it) }
        members.forEach { updateCombatant(it) }
    }

    suspend fun setTurnOrder(
        combatantId: Long,
        order: Int?,
    )

    /** the places of all the listed participants and the turn are written as one change */
    suspend fun setQueue(
        combatId: Long,
        round: Int,
        orders: Map<Long, Int?>,
        turn: Int,
    )

    suspend fun clearTurnOrders(combatId: Long)

    /** the shields kept on a participant without a record until it is taken to the codex, null when it is gone */
    suspend fun getOwnShields(combatantId: Long): Map<DamageType, DamageState>?

    suspend fun setOwnShields(
        combatantId: Long,
        shields: Map<DamageType, DamageState>,
    )

    suspend fun setOwnFacts(
        combatantId: Long,
        facts: List<String>,
    )

    /** the class and subclass of a participant that is only in the fight */
    suspend fun setRole(
        combatantId: Long,
        role: String,
    )

    /** a damage term whose resistance was named after the blow gets its new effect and the hit points it really took */
    suspend fun updateTerm(
        eventId: Long,
        amount: Int,
        effect: HitEffect,
    )

    /** a concentration replaces the one the participant had, the id of the stored mark is returned */
    suspend fun addMark(
        combatantId: Long,
        kind: MarkKind,
        text: String,
        roundsLeft: Int?,
        startedRound: Int,
    ): Long

    suspend fun removeMark(markId: Long)

    fun observeCustomConditions(): Flow<List<CustomCondition>>

    suspend fun addCustomCondition(name: String): Long

    suspend fun attachToSession(
        combatId: Long,
        sessionNoteId: Long?,
    )

    /** a simple fight ends without an [outcome] */
    suspend fun finish(
        combatId: Long,
        outcome: CombatOutcome?,
        finishedAt: LocalDateTime,
    )

    /** takes a finish back, the fight goes on under [sessionNoteId] */
    suspend fun reopen(
        combatId: Long,
        sessionNoteId: Long?,
    )

    /** corrects the result of a finished fight, the finish time stays */
    suspend fun setOutcome(
        combatId: Long,
        outcome: CombatOutcome,
    )

    suspend fun delete(combatId: Long)
}

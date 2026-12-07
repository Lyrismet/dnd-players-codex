package com.lyrismet.incadent.feature.combat.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.lyrismet.incadent.core.campaign.CurrentCampaign
import com.lyrismet.incadent.core.campaign.observe
import com.lyrismet.incadent.core.coroutines.DatabaseDispatcher
import com.lyrismet.incadent.core.identity.newOriginId
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.codex.domain.grouping.decodeVulnerabilities
import com.lyrismet.incadent.feature.codex.domain.grouping.encodeFacts
import com.lyrismet.incadent.feature.codex.domain.grouping.encodeVulnerabilities
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatEvent
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.model.CustomCondition
import com.lyrismet.incadent.feature.combat.domain.model.HitEffect
import com.lyrismet.incadent.feature.combat.domain.model.MarkKind
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import com.lyrismet.incadent.db.Combat as CombatRow

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Suppress("TooManyFunctions")
class CombatRepositoryImpl(
    database: AppDatabase,
    private val current: CurrentCampaign,
) : CombatRepository {
    private val combats = database.combatQueries
    private val combatants = database.combatantQueries
    private val events = database.combatEventQueries
    private val marks = database.combatantMarkQueries
    private val customConditions = database.customConditionQueries

    override fun observeAll(): Flow<List<Combat>> =
        current.observe { campaignId ->
            combine(
                combats.selectAll(campaignId).asFlow().mapToList(DatabaseDispatcher),
                combatants.selectByCampaign(campaignId).asFlow().mapToList(DatabaseDispatcher),
                combatants.selectCodexNamesByCampaign(campaignId).asFlow().mapToList(DatabaseDispatcher),
                events.selectByCampaign(campaignId).asFlow().mapToList(DatabaseDispatcher),
                marks.selectByCampaign(campaignId).asFlow().mapToList(DatabaseDispatcher),
            ) { combatRows, combatantRows, nameRows, eventRows, markRows ->
                val names = nameRows.associate { it.id to it.codex_name }
                val marksByMember = markRows.groupBy({ it.combatant_id }, { it.toDomain() })
                val combatantsByCombat = combatantRows.groupBy { it.combat_id }
                val eventsByCombat = eventRows.groupBy { it.combat_id }
                combatRows.map { row ->
                    row.toDomain(
                        combatantsByCombat[row.id].orEmpty().map {
                            it.toDomain(
                                names[it.id],
                                marksByMember[it.id].orEmpty(),
                            )
                        },
                        eventsByCombat[row.id].orEmpty().map { it.toDomain() },
                    )
                }
                // the grouping and the mapping run here, off the thread that collects
            }.flowOn(DatabaseDispatcher)
        }

    override fun observe(id: Long): Flow<Combat?> =
        current.observe { campaignId ->
            combine(
                combats.selectById(id, campaignId).asFlow().mapToOneOrNull(DatabaseDispatcher),
                combatants.selectByCombat(id).asFlow().mapToList(DatabaseDispatcher),
                combatants.selectCodexNames(id).asFlow().mapToList(DatabaseDispatcher),
                events.selectByCombat(id).asFlow().mapToList(DatabaseDispatcher),
                marks.selectByCombat(id).asFlow().mapToList(DatabaseDispatcher),
            ) { row: CombatRow?, combatantRows, nameRows, eventRows, markRows ->
                val names = nameRows.associate { it.id to it.codex_name }
                val marksByMember = markRows.groupBy({ it.combatant_id }, { it.toDomain() })
                row?.toDomain(
                    combatantRows.map { it.toDomain(names[it.id], marksByMember[it.id].orEmpty()) },
                    eventRows.map { it.toDomain() },
                )
            }.flowOn(DatabaseDispatcher)
        }

    override suspend fun create(
        sessionNoteId: Long?,
        startedAt: LocalDateTime,
    ): Long =
        withContext(DatabaseDispatcher) {
            combats.transactionWithResult {
                combats.insert(sessionNoteId, startedAt, current.requireId(), newOriginId())
                combats.lastInsertRowId().executeAsOne()
            }
        }

    override suspend fun createSimple(
        sessionNoteId: Long?,
        startedAt: LocalDateTime,
        member: Combatant,
        slotsStart: Int?,
    ): Long =
        withContext(DatabaseDispatcher) {
            combats.transactionWithResult {
                combats.insertSimple(
                    sessionNoteId,
                    startedAt,
                    current.requireId(),
                    newOriginId(),
                    member.hpCurrent?.toLong(),
                    slotsStart?.toLong(),
                )
                val id = combats.lastInsertRowId().executeAsOne()
                insertMember(id, member)
                id
            }
        }

    override suspend fun addCombatant(
        combatId: Long,
        combatant: Combatant,
    ): Long =
        withContext(DatabaseDispatcher) {
            combatants.transactionWithResult { insertMember(combatId, combatant) }
        }

    private fun insertMember(
        combatId: Long,
        combatant: Combatant,
    ): Long {
        combatants.insert(
            combat_id = combatId,
            name = combatant.name,
            side = combatant.side,
            npc_id = combatant.npcId,
            species_id = combatant.speciesId,
            party_member_id = combatant.partyMemberId,
            entered_whole = if (combatant.enteredWhole) 1L else 0L,
            state = combatant.state,
            joined_round = combatant.joinedRound.toLong(),
            death_successes = combatant.deathSuccesses.toLong(),
            death_failures = combatant.deathFailures.toLong(),
            temp_hp = combatant.tempHp.toLong(),
            turn_order = combatant.turnOrder?.toLong(),
            stance = combatant.stance,
            captured = if (combatant.captured) 1L else 0L,
            dead = if (combatant.dead) 1L else 0L,
            conditions = combatant.conditions,
            note = combatant.note,
            reaction_available = if (combatant.reactionAvailable) 1L else 0L,
            hp_current = combatant.hpCurrent?.toLong(),
            hp_max = combatant.hpMax?.toLong(),
            role = combatant.role,
            is_label = if (combatant.isLabel) 1L else 0L,
        )
        val id = combatants.lastInsertRowId().executeAsOne()
        // a restored participant comes back with what the fight kept on it
        combatants.updateVulnerabilities(combatant.vulnerabilities.encodeVulnerabilities(), id)
        combatants.updateFacts(combatant.facts.encodeFacts(), id)
        combatant.marks.forEach {
            marks.insert(id, it.kind, it.text, it.roundsLeft?.toLong(), it.startedRound.toLong())
        }
        return id
    }

    override suspend fun addEvent(
        combatId: Long,
        event: CombatEvent,
    ): Long =
        withContext(DatabaseDispatcher) {
            events.transactionWithResult {
                writeEvent(combatId, event)
                events.lastInsertRowId().executeAsOne()
            }
        }

    override suspend fun removeEvent(eventId: Long) {
        withContext(DatabaseDispatcher) { events.deleteById(eventId) }
    }

    override suspend fun removeCombatant(combatantId: Long) {
        withContext(DatabaseDispatcher) { combatants.deleteById(combatantId) }
    }

    override suspend fun setTempHp(
        combatantId: Long,
        tempHp: Int,
    ) {
        withContext(DatabaseDispatcher) { combatants.updateTempHp(tempHp.toLong(), combatantId) }
    }

    override suspend fun linkNpc(
        combatantId: Long,
        npcId: Long?,
        name: String,
    ) {
        withContext(DatabaseDispatcher) { combatants.updateNpc(npcId, name, combatantId) }
    }

    override suspend fun renameCombatant(
        combatantId: Long,
        name: String,
    ) {
        withContext(DatabaseDispatcher) { combatants.updateName(name, combatantId) }
    }

    override suspend fun setLabel(
        combatantId: Long,
        name: String,
        isLabel: Boolean,
    ) {
        withContext(DatabaseDispatcher) { combatants.updateLabel(name, if (isLabel) 1L else 0L, combatantId) }
    }

    override suspend fun getOwnShields(combatantId: Long): Map<DamageType, DamageState>? =
        withContext(DatabaseDispatcher) {
            combatants.selectVulnerabilities(combatantId).executeAsOneOrNull()?.let(::decodeVulnerabilities)
        }

    override suspend fun setOwnShields(
        combatantId: Long,
        shields: Map<DamageType, DamageState>,
    ) {
        withContext(
            DatabaseDispatcher,
        ) { combatants.updateVulnerabilities(shields.encodeVulnerabilities(), combatantId) }
    }

    override suspend fun setOwnFacts(
        combatantId: Long,
        facts: List<String>,
    ) {
        withContext(DatabaseDispatcher) { combatants.updateFacts(facts.encodeFacts(), combatantId) }
    }

    override suspend fun setRole(
        combatantId: Long,
        role: String,
    ) {
        withContext(DatabaseDispatcher) { combatants.updateRole(role, combatantId) }
    }

    override suspend fun updateTerm(
        eventId: Long,
        amount: Int,
        effect: HitEffect,
    ) {
        withContext(DatabaseDispatcher) { events.updateTerm(amount.toLong(), effect, eventId) }
    }

    override suspend fun start(
        combatId: Long,
        startedAt: LocalDateTime,
    ) {
        withContext(DatabaseDispatcher) { combats.start(startedAt, combatId) }
    }

    override suspend fun setTurn(
        combatId: Long,
        round: Int,
        turn: Int,
    ) {
        withContext(DatabaseDispatcher) { combats.updateTurn(round.toLong(), turn.toLong(), combatId) }
    }

    override suspend fun updateCombatant(combatant: Combatant) {
        withContext(DatabaseDispatcher) { writeMember(combatant) }
    }

    override suspend fun record(
        combatId: Long,
        members: List<Combatant>,
        events: List<CombatEvent>,
    ): List<Long> {
        val queries = this.events
        return withContext(DatabaseDispatcher) {
            // one commit for the whole change, so there is one sync and one round of announcements to the listeners
            combatants.transactionWithResult {
                members.forEach { writeMember(it) }
                events.map {
                    writeEvent(combatId, it)
                    queries.lastInsertRowId().executeAsOne()
                }
            }
        }
    }

    override suspend fun unrecord(
        members: List<Combatant>,
        eventIds: List<Long>,
    ) {
        withContext(DatabaseDispatcher) {
            combatants.transaction {
                eventIds.forEach { events.deleteById(it) }
                members.forEach { writeMember(it) }
            }
        }
    }

    private fun writeMember(combatant: Combatant) {
        combatants.updateMember(
            name = combatant.name,
            entered_whole = if (combatant.enteredWhole) 1L else 0L,
            state = combatant.state,
            death_successes = combatant.deathSuccesses.toLong(),
            death_failures = combatant.deathFailures.toLong(),
            temp_hp = combatant.tempHp.toLong(),
            turn_order = combatant.turnOrder?.toLong(),
            stance = combatant.stance,
            captured = if (combatant.captured) 1L else 0L,
            dead = if (combatant.dead) 1L else 0L,
            conditions = combatant.conditions,
            note = combatant.note,
            reaction_available = if (combatant.reactionAvailable) 1L else 0L,
            hp_current = combatant.hpCurrent?.toLong(),
            hp_max = combatant.hpMax?.toLong(),
            role = combatant.role,
            is_label = if (combatant.isLabel) 1L else 0L,
            id = combatant.id,
        )
        if (combatant.partyMemberId != null && combatant.hpMax != null) {
            combatants.mirrorToParty(
                combatant.hpMax.toLong(),
                combatant.hpCurrent?.toLong(),
                combatant.tempHp.toLong(),
                combatant.id,
            )
        }
    }

    private fun writeEvent(
        combatId: Long,
        event: CombatEvent,
    ) {
        events.insert(
            combat_id = combatId,
            round = event.round.toLong(),
            kind = event.kind,
            source_id = event.sourceId,
            target_id = event.targetId,
            amount = event.amount.toLong(),
            damage_type = event.damageType,
            effect = event.effect,
            state = event.state,
            detail = event.detail,
            turn = event.turn.toLong(),
            hit = event.hit.toLong(),
            raw = event.raw.toLong(),
            scale = event.scale,
        )
    }

    override suspend fun setTurnOrder(
        combatantId: Long,
        order: Int?,
    ) {
        withContext(DatabaseDispatcher) { combatants.updateTurnOrder(order?.toLong(), combatantId) }
    }

    override suspend fun setQueue(
        combatId: Long,
        round: Int,
        orders: Map<Long, Int?>,
        turn: Int,
    ) {
        withContext(DatabaseDispatcher) {
            combatants.transaction {
                orders.forEach { (id, order) -> combatants.updateTurnOrder(order?.toLong(), id) }
                combats.updateTurn(round.toLong(), turn.toLong(), combatId)
            }
        }
    }

    override suspend fun clearTurnOrders(combatId: Long) {
        withContext(DatabaseDispatcher) { combatants.clearTurnOrders(combatId) }
    }

    override suspend fun addMark(
        combatantId: Long,
        kind: MarkKind,
        text: String,
        roundsLeft: Int?,
        startedRound: Int,
    ): Long =
        withContext(DatabaseDispatcher) {
            marks.transactionWithResult {
                if (kind == MarkKind.CONCENTRATION) marks.deleteByKind(combatantId, kind)
                marks.insert(combatantId, kind, text, roundsLeft?.toLong(), startedRound.toLong())
                marks.lastInsertRowId().executeAsOne()
            }
        }

    override suspend fun removeMark(markId: Long) {
        withContext(DatabaseDispatcher) { marks.deleteById(markId) }
    }

    override fun observeCustomConditions(): Flow<List<CustomCondition>> =
        current.observe { campaignId ->
            customConditions
                .selectByCampaign(campaignId)
                .asFlow()
                .mapToList(DatabaseDispatcher)
                .map { rows -> rows.map { it.toDomain() } }
        }

    override suspend fun addCustomCondition(name: String): Long =
        withContext(DatabaseDispatcher) {
            customConditions.transactionWithResult {
                customConditions.insert(current.requireId(), name)
                customConditions.lastInsertRowId().executeAsOne()
            }
        }

    override suspend fun attachToSession(
        combatId: Long,
        sessionNoteId: Long?,
    ) {
        withContext(DatabaseDispatcher) { combats.updateSession(sessionNoteId, combatId) }
    }

    override suspend fun finish(
        combatId: Long,
        outcome: CombatOutcome?,
        finishedAt: LocalDateTime,
    ) {
        withContext(DatabaseDispatcher) { combats.updateOutcome(outcome, finishedAt, combatId) }
    }

    override suspend fun reopen(
        combatId: Long,
        sessionNoteId: Long?,
    ) {
        withContext(DatabaseDispatcher) { combats.reopen(sessionNoteId, combatId) }
    }

    override suspend fun setOutcome(
        combatId: Long,
        outcome: CombatOutcome,
    ) {
        withContext(DatabaseDispatcher) { combats.changeOutcome(outcome, combatId) }
    }

    override suspend fun delete(combatId: Long) {
        withContext(DatabaseDispatcher) { combats.deleteById(combatId, current.requireId()) }
    }
}

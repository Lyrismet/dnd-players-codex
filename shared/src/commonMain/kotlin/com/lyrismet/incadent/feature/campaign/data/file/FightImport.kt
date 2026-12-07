package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.domain.model.RecordScope
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase

/** writes the fights of a file, every link follows the maps of the records the import made or matched */
@Suppress("LongParameterList")
internal class FightImport(
    private val database: AppDatabase,
    private val campaignId: String,
    private val sessionMap: Map<Long, Long>,
    private val speciesMap: Map<Long, Long>,
    private val npcMap: Map<Long, Long>,
    private val partyMap: Map<Long, Long>,
    private val journal: ImportJournal,
    private val dedupe: Boolean,
) {
    private val known =
        database.combatQueries
            .selectAll(campaignId)
            .executeAsList()
            .map { it.origin_id }
    private val origins = OriginSet(known)
    private val conditions =
        database.customConditionQueries
            .selectByCampaign(campaignId)
            .executeAsList()
            .mapTo(mutableSetOf()) { it.name.lowercase() }
    private val combatMap = mutableMapOf<Long, Long>()
    private val fighterMap = mutableMapOf<Pair<Long, Long>, Long>()

    /** a fight comes with its session, the rest of its records find their fight and are skipped without one */
    fun isWanted(
        record: FightRecord,
        scope: RecordScope?,
    ): Boolean =
        record !is FileRecord.Combat ||
            record.phase != CombatPhase.FINISHED ||
            scope?.sessions?.contains(record.sessionId) != false

    fun accept(record: FightRecord) {
        when (record) {
            is FileRecord.Combat -> addCombat(record)
            is FileRecord.Fighter -> addFighter(record)
            is FileRecord.Blow -> addBlow(record)
            is FileRecord.Observation -> addObservation(record)
            is FileRecord.Mark -> addMark(record)
        }
    }

    /** a made up state the campaign does not offer yet */
    fun addCondition(record: FileRecord.Condition) {
        if (!conditions.add(record.name.lowercase())) return
        database.customConditionQueries.insert(campaignId, record.name)
        journal.condition(database.customConditionQueries.lastInsertRowId().executeAsOne())
    }

    private fun addCombat(record: FileRecord.Combat) {
        // a fight this campaign already holds comes back with every import of the same file
        if (dedupe && !record.originId.isNullOrBlank() && record.originId in known) return
        if (record.phase != CombatPhase.FINISHED) {
            addLive(record)
        } else {
            record.sessionId?.let(sessionMap::get)?.let { addFinished(record, it) }
        }
    }

    private fun addFinished(
        record: FileRecord.Combat,
        sessionId: Long,
    ) {
        database.combatQueries.insertFinished(
            sessionId,
            record.startedAt,
            record.rounds.toLong(),
            record.turn.toLong(),
            record.outcome.takeIf { record.mode == CombatMode.DETAILED },
            record.finishedAt,
            campaignId,
            origins.claim(record.originId),
            record.mode,
            record.hpStart?.toLong(),
            record.slotsStart?.toLong(),
        )
        combatMap[record.id] = database.combatQueries.lastInsertRowId().executeAsOne()
        journal.combat(combatMap.getValue(record.id))
    }

    // the fight goes on from where it stopped, unless this device already has one under way
    private fun addLive(record: FileRecord.Combat) {
        if (liveFightBlocked(database, campaignId, record.phase)) return
        database.combatQueries.insertLive(
            record.sessionId?.let(sessionMap::get),
            record.phase,
            record.startedAt,
            record.rounds.toLong(),
            record.turn.toLong(),
            campaignId,
            origins.claim(record.originId),
            record.mode,
            record.hpStart?.toLong(),
            record.slotsStart?.toLong(),
        )
        combatMap[record.id] = database.combatQueries.lastInsertRowId().executeAsOne()
        journal.combat(combatMap.getValue(record.id))
    }

    private fun addFighter(record: FileRecord.Fighter) {
        val combatId = combatMap[record.combatId] ?: return
        database.combatantQueries.insert(
            combat_id = combatId,
            name = record.name,
            side = record.side,
            npc_id = record.npcId?.let(npcMap::get),
            species_id = record.speciesId?.let(speciesMap::get),
            party_member_id = record.partyId?.let(partyMap::get),
            entered_whole = if (record.enteredWhole) 1L else 0L,
            state = record.state,
            joined_round = record.joinedRound.toLong(),
            death_successes = record.deathSuccesses.toLong(),
            death_failures = record.deathFailures.toLong(),
            temp_hp = record.tempHp.toLong(),
            turn_order = record.turnOrder?.toLong(),
            stance = record.stance,
            captured = if (record.captured) 1L else 0L,
            dead = if (record.dead) 1L else 0L,
            conditions = record.conditions.toSet(),
            note = record.note,
            reaction_available = if (record.reactionAvailable) 1L else 0L,
            hp_current = record.hpCurrent?.toLong(),
            hp_max = record.hpMax?.toLong(),
            role = record.role,
            is_label = if (record.isLabel) 1L else 0L,
        )
        val id = database.combatantQueries.lastInsertRowId().executeAsOne()
        fighterMap[record.combatId to record.id] = id
        // the insert has no columns for these two, a fighter without them keeps the empty defaults
        if (record.vulnerabilities.isNotEmpty()) {
            database.combatantQueries.updateVulnerabilities(
                record.vulnerabilities,
                id,
            )
        }
        if (record.facts.isNotEmpty()) database.combatantQueries.updateFacts(record.facts, id)
    }

    private fun addMark(record: FileRecord.Mark) {
        val fighter = fighterMap[record.combatId to record.fighterId] ?: return
        database.combatantMarkQueries.insert(
            fighter,
            record.kind,
            record.text,
            record.roundsLeft?.toLong(),
            record.startedRound.toLong(),
        )
    }

    private fun addBlow(record: FileRecord.Blow) {
        val combatId = combatMap[record.combatId] ?: return
        val target = fighterMap[record.combatId to record.targetId] ?: return
        database.combatEventQueries.insert(
            combat_id = combatId,
            round = record.round.toLong(),
            kind = record.kind,
            source_id = record.sourceId?.let { fighterMap[record.combatId to it] },
            target_id = target,
            amount = record.amount.toLong(),
            damage_type = record.damageType,
            effect = record.effect,
            state = record.state,
            detail = record.detail,
            turn = record.turn.toLong(),
            hit = record.hit.toLong(),
            raw = record.raw.toLong(),
            scale = record.scale,
        )
    }

    private fun addObservation(record: FileRecord.Observation) {
        val combatId = combatMap[record.combatId] ?: return
        val speciesId = speciesMap[record.speciesId] ?: return
        database.speciesHitObservationQueries.insert(
            speciesId,
            combatId,
            record.damage.toLong(),
            if (record.died) 1L else 0L,
        )
    }
}

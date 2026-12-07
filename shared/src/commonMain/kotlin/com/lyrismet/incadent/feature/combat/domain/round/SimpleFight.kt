package com.lyrismet.incadent.feature.combat.domain.round

import com.lyrismet.incadent.feature.codex.domain.model.CharacterResource
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.me.domain.slotColumns
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import kotlinx.datetime.LocalDateTime

/** the player's own character a simple fight is for, none while nobody in the party is "я" */
fun List<PartyMember>.ownCharacter(): PartyMember? = firstOrNull { it.isPlayerCharacter }

/** the only participant of a simple fight, it enters with the hit points the sheet has now */
fun simpleSeat(
    member: PartyMember,
    vitals: CharacterVitals?,
): Combatant =
    Combatant(
        id = 0,
        name = member.name,
        side = CombatSide.PARTY,
        npcId = null,
        speciesId = null,
        partyMemberId = member.id,
        enteredWhole = true,
        state = CombatState.WHOLE,
        joinedRound = 1,
        deathSuccesses = 0,
        deathFailures = 0,
        tempHp = vitals?.tempHp ?: 0,
        hpCurrent = member.hpCurrent ?: member.hpMax,
        hpMax = member.hpMax,
    )

/** the free spell slots of the character, kept when a simple fight begins and compared when it ends */
fun freeSlots(resources: List<CharacterResource>): Int = slotColumns(resources).sumOf { it.resource.current }

/** what the journal and the session note tell of a simple fight, [slotsSpent] is zero when none went */
data class SimpleFightLine(
    val rounds: Int,
    val hpStart: Int?,
    val hpEnd: Int?,
    val slotsSpent: Int,
)

/** [slotsNow] is the free slots of the character at the end, the start was kept on the fight */
fun Combat.simpleLine(slotsNow: Int? = null): SimpleFightLine =
    SimpleFightLine(
        rounds = round,
        hpStart = hpStart,
        hpEnd = combatants.firstOrNull()?.let { it.hpCurrent ?: it.hpMax },
        slotsSpent = if (slotsStart == null || slotsNow == null) 0 else (slotsStart - slotsNow).coerceAtLeast(0),
    )

/** closes a simple fight with one note in [sessionId], the undo it returns brings the fight back and takes the note */
class SimpleFightEnd(
    private val combats: CombatRepository,
    private val entries: SessionEntryRepository,
) {
    suspend fun finish(
        combat: Combat,
        sessionId: Long,
        note: String,
        now: LocalDateTime,
    ): suspend () -> Unit {
        val entryId = entries.add(sessionId, note)
        combats.attachToSession(combat.id, sessionId)
        combats.finish(combat.id, null, now)
        return {
            combats.reopen(combat.id, combat.sessionNoteId)
            entries.delete(entryId)
        }
    }
}

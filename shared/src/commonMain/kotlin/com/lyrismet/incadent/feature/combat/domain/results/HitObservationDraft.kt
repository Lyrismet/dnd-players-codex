package com.lyrismet.incadent.feature.combat.domain.results

import com.lyrismet.incadent.feature.combat.domain.forecast.SpeciesHitObservation
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatEventKind
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.Combatant

/** what one enemy of a known species taught: it fell after [damage] or was still up after [damage] */
data class HitObservationDraft(
    val memberId: Long,
    val memberName: String,
    val speciesId: Long,
    val damage: Int,
    val fell: Boolean,
    /** the damage before the blow that dropped it, it was still up after that, 0 when not known */
    val before: Int = 0,
)

/** the fall and, when the blow that did it is known, the damage it stood up to just before */
fun HitObservationDraft.toObservations(): List<SpeciesHitObservation> =
    listOfNotNull(
        SpeciesHitObservation(damage, fell),
        SpeciesHitObservation(before, false).takeIf { fell && before in 1 until damage },
    )

/** the damage a creature had taken when it first went down, none if it stayed up, and the damage in the end */
private class Course(
    val fellAt: Int?,
    val taken: Int,
    val beforeBlow: Int,
)

private fun courseOf(
    combat: Combat,
    member: Combatant,
): Course {
    var taken = 0
    var fellAt: Int? = null
    var beforeBlow = 0
    var lastBlowFrom: Int? = null
    combat.events.filter { it.targetId == member.id }.forEach { event ->
        when (event.kind) {
            CombatEventKind.DAMAGE -> {
                lastBlowFrom = taken
                taken += event.amount
            }
            CombatEventKind.HEAL -> {
                lastBlowFrom = null
                taken = (taken - event.amount).coerceAtLeast(0)
            }
            CombatEventKind.DOWN ->
                if (fellAt == null) {
                    fellAt = taken
                    beforeBlow = lastBlowFrom ?: 0
                }
            else -> lastBlowFrom = null
        }
    }
    return Course(fellAt, taken, beforeBlow)
}

/** only enemies that entered whole count, a creature that came wounded says nothing about its full hit points */
fun hitObservations(combat: Combat): List<HitObservationDraft> =
    combat.combatants
        .filter { it.side == CombatSide.ENEMY && it.enteredWhole }
        .mapNotNull { member -> member.speciesId?.let { observationOf(combat, member, it) } }

private fun observationOf(
    combat: Combat,
    member: Combatant,
    speciesId: Long,
): HitObservationDraft? {
    val course = courseOf(combat, member)
    val fell = course.fellAt
    return when {
        fell != null && fell > 0 ->
            HitObservationDraft(
                member.id,
                member.name,
                speciesId,
                fell,
                true,
                course.beforeBlow,
            )
        fell == null && course.taken > 0 && !member.captured ->
            HitObservationDraft(member.id, member.name, speciesId, course.taken, false)
        else -> null
    }
}

/** what the others of the species in this fight taught so far, without the one that asks */
fun hitObservationsOf(
    combat: Combat,
    speciesId: Long,
    except: Long,
): List<SpeciesHitObservation> =
    combat.combatants
        .filter { it.side == CombatSide.ENEMY && it.enteredWhole && it.speciesId == speciesId && it.id != except }
        .mapNotNull { observationOf(combat, it, speciesId) }
        .flatMap { it.toObservations() }

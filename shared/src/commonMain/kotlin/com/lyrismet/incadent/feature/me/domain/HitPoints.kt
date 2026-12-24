package com.lyrismet.incadent.feature.me.domain

import com.lyrismet.incadent.core.hp.missingHitPoints
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.codex.domain.model.PartyStatRanges

/** the hit points left, a character that never took a hit has all of them */
val CharacterVitals.currentHp: Int get() = hpCurrent ?: hpMax ?: 0

/** what a heal to the maximum adds, none while the maximum is not set */
val CharacterVitals.missingHp: Int? get() = hpMax?.let { missingHitPoints(currentHp, it) }

/** how a number typed on the hit point keypad changes the hit points, MAX sets the maximum itself */
enum class HitPointMode { DAMAGE, HEAL, TEMP, MAX }

/** one change of the hit points: temporary ones soak up damage first, healing from zero ends the death saves */
fun CharacterVitals.hit(
    mode: HitPointMode,
    amount: Int,
): CharacterVitals {
    val value = amount.coerceAtLeast(0)
    val current = currentHp
    return when (mode) {
        HitPointMode.DAMAGE -> {
            val soaked = minOf(tempHp, value)
            copy(hpCurrent = (current - (value - soaked)).coerceAtLeast(0), tempHp = tempHp - soaked)
        }
        HitPointMode.HEAL -> {
            val healed = hpMax?.let { minOf(it, current + value) } ?: (current + value)
            // a character back on their feet starts the death saves over
            copy(hpCurrent = healed).let {
                if (healed > 0) it.copy(deathSavesSuccess = 0, deathSavesFailure = 0) else it
            }
        }
        HitPointMode.TEMP -> copy(tempHp = value)
        // a typed maximum is exact, the hit points left never stay above it and a full character stays full
        HitPointMode.MAX ->
            if (value < 1) {
                this
            } else {
                val max = value.coerceIn(PartyStatRanges.hpMax)
                copy(hpMax = max, hpCurrent = hpCurrent?.let { minOf(it, max) }, hpMaxApprox = false)
            }
    }
}

/** a number typed on a fight keypad, while the maximum is unset it becomes both the maximum and the hit points left */
fun CharacterVitals.hitInFight(
    mode: HitPointMode,
    amount: Int,
): CharacterVitals {
    if (hpMax != null) return hit(mode, amount)
    val set = hit(HitPointMode.MAX, amount)
    return if (set.hpMax == null) this else set.copy(hpCurrent = set.hpMax)
}

/** where a character on zero hit points stands in the death saves */
enum class DeathSaveState { DYING, STABLE, DEAD }

private const val DEATH_SAVE_LIMIT = 3

fun CharacterVitals.deathSaveState(): DeathSaveState =
    when {
        deathSavesFailure >= DEATH_SAVE_LIMIT -> DeathSaveState.DEAD
        deathSavesSuccess >= DEATH_SAVE_LIMIT -> DeathSaveState.STABLE
        else -> DeathSaveState.DYING
    }

/** a character is down when they have hit points to lose and none left */
val CharacterVitals.isDown: Boolean get() = hpMax != null && hpCurrent == 0

/** a death save dot pressed: the count moves to that dot, pressing the last filled one empties it */
fun Int.withDeathSaveDot(index: Int): Int = if (index < this) index else index + 1

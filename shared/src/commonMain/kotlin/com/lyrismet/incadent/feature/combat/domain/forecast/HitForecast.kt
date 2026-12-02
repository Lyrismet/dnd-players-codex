package com.lyrismet.incadent.feature.combat.domain.forecast

import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import kotlin.math.roundToInt

/** a state marked on the master's words, with the damage and healing at that moment and the place on the scale */
data class StateMark(
    val state: CombatState,
    val damageAtMark: Int,
    val healedAtMark: Int = 0,
    val permille: Int? = null,
)

/** the hit points left as the player typed them, with the damage and healing the participant had at that moment */
data class ExactMark(
    val remaining: Int,
    val damageAtMark: Int,
    val healedAtMark: Int = 0,
)

/** what a past fight taught about the species: it died or survived after [damage] */
data class SpeciesHitObservation(
    val damage: Int,
    val died: Boolean,
)

data class HitForecastInput(
    val damageTaken: Int,
    val marks: List<StateMark> = emptyList(),
    val speciesObservations: List<SpeciesHitObservation> = emptyList(),
    val healed: Int = 0,
    val exact: ExactMark? = null,
    /** the maximums the others of its kind in this fight point to, from their words and typed hit points */
    val herdMaxes: List<Int> = emptyList(),
)

/** hit points typed by hand for a species are a maximum known to the point */
fun manualHitObservations(hitPoints: Int?): List<SpeciesHitObservation> =
    hitPoints?.let { listOf(SpeciesHitObservation(it, true), SpeciesHitObservation(it - 1, false)) }.orEmpty()

/** where an estimate comes from, the scale the player moved or what earlier fights taught about the species */
enum class ForecastSource { SCALE, SPECIES }

sealed interface HitForecast {
    data object Unknown : HitForecast

    /** the participant has more than [damage] hits, the fact that it is still standing */
    data class AtLeast(
        val damage: Int,
    ) : HitForecast

    data class Estimate(
        val max: Int,
        val remaining: Int,
        val source: ForecastSource = ForecastSource.SCALE,
        /** the left that fits the facts so far, none when the facts pin the number down */
        val remainingRange: IntRange? = null,
    ) : HitForecast

    /** typed by the player and moved on by the damage and healing told since, [max] is what the typing added up to */
    data class Exact(
        val remaining: Int,
        val max: Int? = null,
    ) : HitForecast
}

private const val FULL_PERMILLE = 1000.0

// max hits per damage taken at the mark, 22 at bloodied is about 44 and 22 at barely standing is about 29
private val MARK_MAX_PER_DAMAGE =
    mapOf(
        CombatState.BLOODIED to 2.0,
        CombatState.BARELY_STANDING to 4.0 / 3.0,
    )

fun forecastHits(input: HitForecastInput): HitForecast {
    val exact = exactRemaining(input)
    return if (exact != null) HitForecast.Exact(exact, exactMax(input)) else estimateFromFacts(input)
}

private fun estimateFromFacts(input: HitForecastInput): HitForecast {
    val taken = netDamage(input.damageTaken, input.healed)
    val survivedAfter = input.speciesObservations.filter { !it.died }.maxOfOrNull { it.damage } ?: 0
    val floor = maxOf(taken, survivedAfter)
    val marked = markMax(input.marks)
    val kind = if (marked == null) kindEstimate(input, floor) else null
    val estimate = marked ?: kind?.max
    val source = if (marked != null) ForecastSource.SCALE else ForecastSource.SPECIES
    return when {
        estimate != null && estimate > floor ->
            HitForecast.Estimate(
                estimate,
                (estimate - taken).coerceAtLeast(0),
                source,
                kind?.range?.let { (it.first - taken).coerceAtLeast(1)..(it.last - taken).coerceAtLeast(1) },
            )
        floor > 0 -> HitForecast.AtLeast(floor)
        else -> HitForecast.Unknown
    }
}

private class KindEstimate(
    val max: Int,
    val range: IntRange?,
)

/** the maximum from the others of the kind, the facts bound it from both sides, then the herd, then the old deaths */
private fun kindEstimate(
    input: HitForecastInput,
    floor: Int,
): KindEstimate? {
    val fell = input.speciesObservations.filter { it.died }.map { it.damage }
    val high = fell.minOrNull()
    val survived = input.speciesObservations.any { !it.died }
    val herd = input.herdMaxes.filter { it > floor }.sorted()
    return when {
        survived && high != null && floor + 1 <= high ->
            KindEstimate((floor + 1 + high + 1) / 2, (floor + 1..high).takeIf { it.first < it.last })
        herd.isNotEmpty() ->
            KindEstimate(
                herd[herd.size / 2],
                (herd.first()..herd.last()).takeIf { it.first < it.last },
            )
        fell.isNotEmpty() -> KindEstimate(fell.average().roundToInt(), null)
        else -> null
    }
}

private fun netDamage(
    damage: Int,
    healed: Int,
): Int = (damage - healed).coerceAtLeast(0)

/** the damage that was taken when the hit points were typed plus what was left is the whole maximum */
private fun exactMax(input: HitForecastInput): Int? =
    input.exact?.let { netDamage(it.damageAtMark, it.healedAtMark) + it.remaining }

private fun exactRemaining(input: HitForecastInput): Int? {
    val exact = input.exact
    return if (exact == null) {
        null
    } else {
        val moved = (input.damageTaken - exact.damageAtMark) - (input.healed - exact.healedAtMark)
        (exact.remaining - moved).coerceAtLeast(0)
    }
}

internal fun markMax(marks: List<StateMark>): Int? {
    val mark =
        marks.lastOrNull {
            (it.permille != null || it.state in MARK_MAX_PER_DAMAGE) &&
                netDamage(it.damageAtMark, it.healedAtMark) > 0 &&
                maxPerDamage(it) != null
        }
    val factor = mark?.let(::maxPerDamage)
    return if (mark != null && factor != null) {
        (netDamage(mark.damageAtMark, mark.healedAtMark) * factor).roundToInt()
    } else {
        null
    }
}

/** how many times the damage taken at the mark the maximum is, none at the whole end of the scale */
private fun maxPerDamage(mark: StateMark): Double? =
    when {
        mark.permille == null -> MARK_MAX_PER_DAMAGE.getValue(mark.state)
        mark.permille >= FULL_PERMILLE -> null
        else -> 1.0 / (1.0 - mark.permille / FULL_PERMILLE)
    }

package com.lyrismet.incadent.core.dice

import com.lyrismet.incadent.core.format.MINUS
import org.jetbrains.compose.resources.StringResource
import kotlin.random.Random
import kotlin.time.Instant

const val MAX_DICE_OF_A_KIND = 20
const val MAX_DICE_BONUS = 50

private const val SEPARATE = " · "

/** a die of the set, named "d" and its sides in every language */
@Suppress("MagicNumber") // the sides are what the dice are called
enum class Die(
    val sides: Int,
) {
    D4(4),
    D6(6),
    D8(8),
    D10(10),
    D12(12),
    D20(20),
    D100(100),
    ;

    val label: String get() = "d$sides"
}

/** the dice on the table in the order they were picked and a flat bonus */
data class DicePool(
    val counts: Map<Die, Int> = emptyMap(),
    val bonus: Int = 0,
) {
    val isEmpty: Boolean get() = counts.isEmpty()

    // every d20 is its own roll with the bonus (attacks, checks) and is never summed, a lone one reads the same
    val separateD20: Boolean get() = (counts[Die.D20] ?: 0) > 0 && counts.values.sum() > 1

    /** "5d20", the d20 part of a pool that rolls them separately */
    val d20Formula: String get() = term(Die.D20, counts[Die.D20] ?: 0)

    /** the dice summed beside separate d20, null when there are none */
    val rest: DicePool? get() = copy(counts = counts - Die.D20).takeIf { separateD20 && !it.isEmpty }

    // a die that drops to none leaves the order, picked again it goes to the end
    fun stepped(
        die: Die,
        delta: Int,
    ): DicePool {
        val count = ((counts[die] ?: 0) + delta).coerceIn(0, MAX_DICE_OF_A_KIND)
        return copy(counts = if (count == 0) counts - die else counts + (die to count))
    }

    fun withBonus(delta: Int): DicePool = copy(bonus = (bonus + delta).coerceIn(-MAX_DICE_BONUS, MAX_DICE_BONUS))

    /** "d8 + 2d6 + d4 + 3" */
    val formula: String get() = joinWithBonus(counts.map { (die, count) -> term(die, count) }, bonus)

    fun roll(
        random: Random,
        at: Instant,
    ): DiceRoll =
        DiceRoll(
            this,
            counts.flatMap { (die, count) ->
                List(count) { random.nextInt(1, die.sides + 1) }
            },
            at,
        )
}

/** one d20 with the [bonus] of the sheet, a bonus not known yet adds nothing */
fun d20Check(bonus: Int?): DicePool = DicePool(mapOf(Die.D20 to 1), bonus ?: 0)

/** one throw, [values] in the order of the pool, [label] names the check it was made for */
data class DiceRoll(
    val pool: DicePool,
    val values: List<Int>,
    val at: Instant,
    val label: StringResource? = null,
) {
    /** the die of every value */
    val dice: List<Die> get() = pool.counts.flatMap { (die, count) -> List(count) { die } }

    /** the same roll is always thrown the same way, a hash of the pool would differ from launch to launch */
    val seed: Int get() = values.hashCode() xor at.hashCode()

    private val d20Values: List<Int> get() = values.filterIndexed { i, _ -> dice[i] == Die.D20 }
    private val restValues: List<Int> get() = values.filterIndexed { i, _ -> dice[i] != Die.D20 }

    val total: Int get() = values.sum() + pool.bonus

    /** every d20 with the bonus on its own, "23 · 15 · 28", null when the pool is summed */
    val d20Results: String?
        get() = if (pool.separateD20) d20Values.joinToString(SEPARATE) { (it + pool.bonus).toString() } else null

    /** what the d20 showed, "13 · 5 · 18", null when the pool is summed */
    val d20Numbers: String? get() = if (pool.separateD20) d20Values.joinToString(SEPARATE) else null

    /** the other dice beside separate d20 as a summed roll of their own, null when there are none */
    val rest: DiceRoll? get() = pool.rest?.let { copy(pool = it, values = restValues) }

    /** "6 + 4 + 2 + 3 + 3", null for separate d20 and for a lone die without a bonus whose number is the total */
    val numbers: String?
        get() =
            when {
                pool.separateD20 -> null
                values.size == 1 && pool.bonus == 0 -> null
                else -> joinWithBonus(values.map(Int::toString), pool.bonus)
            }
}

/** the sheet's table, [faded] once the pool changes after a throw until the next one */
data class DiceTable(
    val pool: DicePool = DicePool(),
    val last: DiceRoll? = null,
    val faded: Boolean = false,
) {
    fun stepped(
        die: Die,
        delta: Int,
    ): DiceTable = changed(pool.stepped(die, delta))

    fun withBonus(delta: Int): DiceTable = changed(pool.withBonus(delta))

    fun rolled(roll: DiceRoll): DiceTable = copy(last = roll, faded = false)

    fun reset(): DiceTable = DiceTable()

    private fun changed(next: DicePool): DiceTable = if (next == pool) this else copy(pool = next, faded = last != null)
}

private fun term(
    die: Die,
    count: Int,
): String = if (count == 1) die.label else "$count${die.label}"

internal fun joinWithBonus(
    parts: List<String>,
    bonus: Int,
): String =
    buildString {
        append(parts.joinToString(" + "))
        if (bonus > 0) append(" + $bonus")
        if (bonus < 0) append(" $MINUS ${-bonus}")
    }

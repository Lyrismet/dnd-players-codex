package com.lyrismet.incadent.core.dice

import com.lyrismet.incadent.core.format.MINUS
import kotlin.random.Random
import kotlin.time.Instant

const val MAX_DICE_OF_A_KIND = 20
const val MAX_DICE_BONUS = 50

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
    val formula: String
        get() = joinWithBonus(counts.map { (die, count) -> if (count == 1) die.label else "$count${die.label}" }, bonus)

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

/** one throw, [values] in the order of the pool */
data class DiceRoll(
    val pool: DicePool,
    val values: List<Int>,
    val at: Instant,
) {
    val total: Int get() = values.sum() + pool.bonus

    /** "6 + 4 + 2 + 3 + 3", null for a lone die without a bonus whose number is the total itself */
    val numbers: String?
        get() = if (values.size == 1 && pool.bonus == 0) null else joinWithBonus(values.map(Int::toString), pool.bonus)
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

private fun joinWithBonus(
    parts: List<String>,
    bonus: Int,
): String =
    buildString {
        append(parts.joinToString(" + "))
        if (bonus > 0) append(" + $bonus")
        if (bonus < 0) append(" $MINUS ${-bonus}")
    }

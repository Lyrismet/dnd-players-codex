package com.lyrismet.incadent.core.dice

import com.lyrismet.incadent.core.format.MINUS
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

// hands out the given numbers in turn, so a throw is known ahead
private class FixedRolls(
    vararg values: Int,
) : Random() {
    private val queue = ArrayDeque(values.toList())

    override fun nextBits(bitCount: Int): Int = error("unused")

    override fun nextInt(
        from: Int,
        until: Int,
    ): Int = queue.removeFirst().also { check(it in from until until) }
}

private val AT = Instant.fromEpochMilliseconds(0)

private fun pool(vararg dice: Pair<Die, Int>): DicePool =
    dice.fold(DicePool()) { pool, (die, count) -> pool.stepped(die, count) }

class DiceTest {
    @Test
    fun `the total is the dice and the bonus`() {
        val roll = pool(Die.D8 to 1, Die.D6 to 2, Die.D4 to 1).withBonus(3).roll(FixedRolls(6, 4, 2, 3), AT)
        assertEquals(listOf(6, 4, 2, 3), roll.values)
        assertEquals(18, roll.total)
    }

    @Test
    fun `the numbers and the formula keep the order the dice were picked in`() {
        val roll = pool(Die.D8 to 1, Die.D6 to 2, Die.D4 to 1).withBonus(3).roll(FixedRolls(6, 4, 2, 3), AT)
        assertEquals("6 + 4 + 2 + 3 + 3", roll.numbers)
        assertEquals("d8 + 2d6 + d4 + 3", roll.pool.formula)
    }

    @Test
    fun `a die picked again after it dropped to none goes to the end`() {
        val pool = pool(Die.D20 to 1, Die.D6 to 1).stepped(Die.D20, -1).stepped(Die.D20, 1)
        assertEquals("d6 + d20", pool.formula)
    }

    @Test
    fun `a lone die without a bonus shows only its formula`() {
        val roll = pool(Die.D20 to 1).roll(FixedRolls(14), AT)
        assertNull(roll.numbers)
        assertEquals("d20", roll.pool.formula)
        assertEquals("14 + 2", pool(Die.D20 to 1).withBonus(2).roll(FixedRolls(14), AT).numbers)
    }

    @Test
    fun `a negative bonus is taken away with a true minus`() {
        val roll = pool(Die.D12 to 1).withBonus(-2).roll(FixedRolls(7), AT)
        assertEquals(5, roll.total)
        assertEquals("7 − 2", roll.numbers)
        assertEquals("d12 − 2", roll.pool.formula)
    }

    @Test
    fun `the counts and the bonus stay inside their limits`() {
        val pool = DicePool().stepped(Die.D6, MAX_DICE_OF_A_KIND + 5).stepped(Die.D4, -1).withBonus(MAX_DICE_BONUS * 2)
        assertEquals(mapOf(Die.D6 to MAX_DICE_OF_A_KIND), pool.counts)
        assertEquals(MAX_DICE_BONUS, pool.bonus)
        assertEquals(-MAX_DICE_BONUS, DicePool().withBonus(-MAX_DICE_BONUS * 2).bonus)
    }

    @Test
    fun `a d100 rolls up to a hundred`() {
        val roll = pool(Die.D100 to 1).roll(FixedRolls(100), AT)
        assertEquals(100, roll.total)
    }

    @Test
    fun `changing the dice after a throw fades the card until the next throw`() {
        val table = DiceTable().stepped(Die.D6, 1)
        val thrown = table.rolled(table.pool.roll(FixedRolls(3), AT))
        assertFalse(thrown.faded)

        val changed = thrown.stepped(Die.D6, 1)
        assertTrue(changed.faded)
        assertTrue(changed.stepped(Die.D6, -1).faded)
        assertTrue(thrown.withBonus(1).faded)
        assertFalse(changed.rolled(changed.pool.roll(FixedRolls(1, 2), AT)).faded)
    }

    @Test
    fun `a change that leaves the dice as they were does not fade the card`() {
        val table = DiceTable().stepped(Die.D20, MAX_DICE_OF_A_KIND)
        val thrown = table.rolled(table.pool.roll(FixedRolls(*IntArray(MAX_DICE_OF_A_KIND) { 1 }), AT))
        assertFalse(thrown.stepped(Die.D20, 1).faded)
    }

    @Test
    fun `reset clears the dice the bonus and the card`() {
        val table = DiceTable().stepped(Die.D8, 2).withBonus(3)
        val thrown = table.rolled(table.pool.roll(FixedRolls(1, 2), AT))
        assertEquals(DiceTable(), thrown.reset())
    }

    @Test
    fun `the history keeps the last twenty throws newest first`() {
        val history = DiceHistory()
        repeat(DICE_HISTORY_SIZE + 5) { i ->
            history.add(pool(Die.D20 to 1).roll(FixedRolls(i % 20 + 1), Instant.fromEpochMilliseconds(i.toLong())))
        }
        val rolls = history.rolls.value
        assertEquals(DICE_HISTORY_SIZE, rolls.size)
        assertEquals(DICE_HISTORY_SIZE + 4L, rolls.first().at.toEpochMilliseconds())
        assertEquals(5L, rolls.last().at.toEpochMilliseconds())
    }

    @Test
    fun `a check of the sheet is one d20 with its bonus`() {
        val history = DiceHistory()
        val roll = history.roll(d20Check(5), random = FixedRolls(12))
        assertEquals(17, roll.total)
        assertEquals("12 + 5", roll.numbers)
        assertEquals("d20 + 5", roll.pool.formula)
        assertEquals(listOf(roll), history.rolls.value)
        assertEquals("d20", d20Check(null).formula)
        assertEquals("d20 $MINUS 1", d20Check(-1).formula)
    }

    @Test
    fun `clearing the history empties it`() {
        val history = DiceHistory()
        history.add(pool(Die.D4 to 1).roll(FixedRolls(2), AT))
        history.clear()
        assertTrue(history.rolls.value.isEmpty())
    }

    @Test
    fun `several d20 are separate rolls each with the bonus`() {
        val roll = pool(Die.D20 to 5).withBonus(10).roll(FixedRolls(13, 5, 18, 2, 9), AT)
        assertEquals("23 · 15 · 28 · 12 · 19", roll.d20Results)
        assertEquals("13 · 5 · 18 · 2 · 9", roll.d20Numbers)
        assertEquals("5d20", roll.pool.d20Formula)
        assertNull(roll.numbers)
        assertNull(roll.rest)
    }

    @Test
    fun `a lone d20 is summed with its bonus as before`() {
        val roll = pool(Die.D20 to 1).withBonus(10).roll(FixedRolls(13), AT)
        assertNull(roll.d20Results)
        assertEquals(23, roll.total)
        assertEquals("13 + 10", roll.numbers)
    }

    @Test
    fun `other dice beside the d20 are summed with the bonus once`() {
        val roll = pool(Die.D6 to 2, Die.D20 to 1).withBonus(3).roll(FixedRolls(4, 2, 11), AT)
        assertEquals("14", roll.d20Results)
        val rest = assertNotNull(roll.rest)
        assertEquals("2d6 + 3", rest.pool.formula)
        assertEquals("4 + 2 + 3", rest.numbers)
        assertEquals(9, rest.total)
    }
}

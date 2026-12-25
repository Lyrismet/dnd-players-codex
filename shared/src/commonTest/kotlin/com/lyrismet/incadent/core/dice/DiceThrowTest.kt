package com.lyrismet.incadent.core.dice

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val WIDTH = 411f
private const val HEIGHT = 840f
private const val LARGEST = 60f
private const val LONG_AFTER = 99f

class DiceThrowTest {
    private fun thrown(
        count: Int,
        seed: Int,
    ): DiceThrow {
        val side = dieSize(count, WIDTH, HEIGHT, LARGEST)
        return throwDice(count, ThrowSpace(side, WIDTH, HEIGHT, WIDTH / 2, 790f), Random(seed))
    }

    private fun everyThrow(check: (DiceThrow, Int) -> Unit) {
        for (count in listOf(1, 2, 4, 10, 40)) repeat(40) { check(thrown(count, it), count) }
        repeat(3) { check(thrown(Die.entries.size * MAX_DICE_OF_A_KIND, it), Die.entries.size * MAX_DICE_OF_A_KIND) }
    }

    @Test
    fun `every die stops flat on the table and at most 8 degrees from straight`() =
        everyThrow { thrown, _ ->
            thrown.dice.map { it.poseAt(LONG_AFTER) }.forEach { pose ->
                val degrees = atan2(pose.turn[1, 0], pose.turn[0, 0]) * 180 / PI
                assertTrue(abs(degrees) <= MAX_REST_TILT_DEGREES + 0.01, "tilt $degrees")
                assertEquals(1f, pose.turn[2, 2], 0.0001f)
                assertEquals(0f, pose.height, 0.05f)
            }
        }

    @Test
    fun `the side that ends up on top has the value and the others have other numbers of the die`() =
        Die.entries.forEach { die ->
            (1..die.sides).forEach { value ->
                val numbers = sideNumbers(die, value)
                assertEquals(value, numbers.first())
                assertTrue(numbers.all { it in 1..die.sides })
                assertEquals(minOf(numbers.size, die.sides), numbers.distinct().size, "$die $numbers")
            }
        }

    @Test
    fun `dice at rest keep apart and stay on the table`() =
        everyThrow { thrown, count ->
            val side = dieSize(count, WIDTH, HEIGHT, LARGEST)
            val rest = thrown.dice.map { it.poseAt(LONG_AFTER) }
            rest.forEachIndexed { i, a ->
                assertTrue(a.x in DIE_REACH..WIDTH / side - DIE_REACH && a.y in DIE_REACH..HEIGHT / side - DIE_REACH)
                rest.drop(i + 1).forEach { b -> assertTrue(hypot(a.x - b.x, a.y - b.y) >= 2 * DIE_REACH - 0.001f) }
            }
        }

    @Test
    fun `a throw takes from about one second to three`() =
        everyThrow { thrown, _ -> assertTrue(thrown.seconds in 0.8f..3f, "${thrown.seconds}") }

    @Test
    fun `a die flies up from the hand then bounces and tumbles before it stops`() =
        repeat(40) { seed ->
            val die = thrown(1, seed).dice.single()
            val poses = (0..(die.restsAt * 60).toInt()).map { die.poseAt(it / 60f) }
            assertTrue(poses.first().y > poses.last().y)
            assertTrue(poses.maxOf { it.height } > 1.2f)
            val bounces = poses.windowed(3).count { (a, b, c) -> b.height < a.height && b.height < c.height }
            assertTrue(bounces >= 2, "bounces $bounces")
            // the side that ends on top was turned away on the way
            assertTrue(poses.minOf { it.turn[2, 2] } < 0f)
        }

    @Test
    fun `no die jumps between two frames`() =
        everyThrow { thrown, _ ->
            thrown.dice.forEach { die ->
                (0..(die.restsAt * 60).toInt()).map { die.poseAt(it / 60f) }.zipWithNext { a, b ->
                    assertTrue(hypot(a.x - b.x, a.y - b.y) < 1f)
                    assertTrue(abs(a.height - b.height) < 0.6f)
                }
            }
        }

    @Test
    fun `the same seed repeats the path and another one does not`() {
        fun path(seed: Int) =
            thrown(3, seed).dice.flatMap { die -> (0..60).map { die.poseAt(it / 30f) } }.map {
                it.x to
                    it.y
            }
        assertEquals(path(5), path(5))
        assertNotEquals(path(5), path(6))
    }
}

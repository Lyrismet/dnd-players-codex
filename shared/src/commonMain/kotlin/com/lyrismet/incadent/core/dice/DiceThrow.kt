package com.lyrismet.incadent.core.dice

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** how far from straight a die may lie, its number has to stay readable */
internal const val MAX_REST_TILT_DEGREES = 8f

/** the circle a die keeps for itself, a rounded side turned any way and its value badge fit inside */
internal const val DIE_REACH = 0.7f

private const val STEPS_PER_SECOND = 240
private const val STEPS_PER_FRAME = 2
internal const val STEP = 1f / STEPS_PER_SECOND
private const val MAX_STEPS = STEPS_PER_SECOND * 6
private const val TABLE_FILL = 0.5f

/** where a die is at one moment, [x] and [y] are its middle on the table and [height] is over its resting place */
internal class DiePose(
    val x: Float,
    val y: Float,
    val height: Float,
    val turn: DieTurn,
)

/** the whole path of one die, it lies still from [restsAt] seconds on */
internal class ThrownDie(
    val restsAt: Float,
    val leavesAt: Float,
    private val frames: List<DiePath>,
    private val toRest: DieTurn,
    private val yawShift: Float,
) {
    fun poseAt(seconds: Float): DiePose {
        val at = (seconds * STEPS_PER_SECOND / STEPS_PER_FRAME).coerceIn(0f, frames.lastIndex.toFloat())
        val from = frames[at.toInt()]
        val to = frames[min(at.toInt() + 1, frames.lastIndex)]
        val part = at - at.toInt()

        fun between(value: (DiePath) -> Float) = value(from) + (value(to) - value(from)) * part
        return DiePose(
            x = between(DiePath::x),
            y = between(DiePath::y),
            height = between(DiePath::z) - 0.5f,
            turn = turnOf(between(DiePath::yaw) + yawShift, between(DiePath::tipX), between(DiePath::tipY)) * toRest,
        )
    }
}

/** a finished throw, lengths are in sides of a die */
internal class DiceThrow(
    val dice: List<ThrownDie>,
) {
    val seconds: Float = dice.maxOfOrNull { it.restsAt } ?: 0f
}

internal class DiePath(
    val x: Float,
    val y: Float,
    val z: Float,
    val yaw: Float,
    val tipX: Float,
    val tipY: Float,
)

/** the side of a die so that [count] of them have room on the table, [largest] when there is plenty */
internal fun dieSize(
    count: Int,
    width: Float,
    height: Float,
    largest: Float,
): Float =
    min(
        largest,
        sqrt(
            TABLE_FILL * width * height / (PI.toFloat() * DIE_REACH * DIE_REACH * count.coerceAtLeast(1)),
        ),
    )

/** the table with walls and the place of the hand over it, [side] is the size of a die the lengths are counted in */
internal class ThrowSpace(
    val side: Float,
    width: Float,
    height: Float,
    fromX: Float,
    fromY: Float,
) {
    val width = width / side
    val height = height / side
    val fromX = fromX / side
    val fromY = fromY / side
}

/**
 * throws [count] dice over the [space]. Gravity, hits, friction and knocks are played out ahead in small steps, the
 * values are known before, so a die may stop on any of its sides and the whole path is turned to have the right one up
 * and nearly straight
 */
internal fun throwDice(
    count: Int,
    space: ThrowSpace,
    random: Random,
): DiceThrow {
    val table = ThrowTable(space, random)
    val bodies = List(count) { table.takeInHand(it, count) }
    val paths = bodies.map { mutableListOf(it.path()) }
    var step = 0
    while (step < MAX_STEPS && !table.settled(bodies)) {
        repeat(STEPS_PER_FRAME) { table.advance(bodies, ++step * STEP) }
        bodies.forEachIndexed { i, body -> paths[i] += body.path() }
    }
    return DiceThrow(bodies.mapIndexed { i, body -> body.rested(paths[i], random) })
}

internal fun turnOf(
    yaw: Float,
    tipX: Float,
    tipY: Float,
): DieTurn = DieTurn.flat(yaw) * DieTurn.aroundX(tipX) * DieTurn.aroundY(tipY)

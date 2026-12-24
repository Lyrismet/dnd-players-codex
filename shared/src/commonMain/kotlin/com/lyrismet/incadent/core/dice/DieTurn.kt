package com.lyrismet.incadent.core.dice

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val AXES = 3

/** how a die is turned in space, x goes right, y down the screen and z out of the table to the eye */
internal class DieTurn private constructor(
    private val m: FloatArray,
) {
    operator fun get(
        row: Int,
        column: Int,
    ): Float = m[row * AXES + column]

    /** this turn made after [first] */
    operator fun times(first: DieTurn): DieTurn =
        build { r, c ->
            0f + this[r, 0] * first[0, c] + this[r, 1] * first[1, c] + this[r, 2] * first[2, c]
        }

    fun inverse(): DieTurn = build { r, c -> this[c, r] }

    /** how high the middle of a cube with a unit side stands over the table it touches */
    val support: Float get() = (abs(this[2, 0]) + abs(this[2, 1]) + abs(this[2, 2])) / 2

    companion object {
        private inline fun build(cell: (Int, Int) -> Float) =
            DieTurn(
                FloatArray(AXES * AXES) {
                    cell(
                        it / AXES,
                        it % AXES,
                    )
                },
            )

        fun flat(angle: Float): DieTurn {
            val (s, c) = sin(angle) to cos(angle)
            return DieTurn(floatArrayOf(c, -s, 0f, s, c, 0f, 0f, 0f, 1f))
        }

        fun aroundX(angle: Float): DieTurn {
            val (s, c) = sin(angle) to cos(angle)
            return DieTurn(floatArrayOf(1f, 0f, 0f, 0f, c, -s, 0f, s, c))
        }

        fun aroundY(angle: Float): DieTurn {
            val (s, c) = sin(angle) to cos(angle)
            return DieTurn(floatArrayOf(c, 0f, s, 0f, 1f, 0f, -s, 0f, c))
        }

        /** the six sides of a die, the third column of each is where the side looks */
        val sides: List<DieTurn> =
            (0 until 4).map { aroundX(it * QUARTER_TURN) } + listOf(aroundY(QUARTER_TURN), aroundY(-QUARTER_TURN))
    }
}

internal const val QUARTER_TURN = 1.5707964f

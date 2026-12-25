package com.lyrismet.incadent.core.dice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.time.Instant

private const val WIDTH = 411
private const val HEIGHT = 700

// single moments of the throw, the window it plays in is not seen by the capture
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class DiceThrowScreenshotTest {
    private val mixed = DicePool(Die.entries.associateWith { 1 })

    @Test
    fun `dice in the air show the sides they turn`() =
        capture("dice/throw_flight.png", mixed, listOf(3, 5, 8, 10, 11, 17, 100), 0.45f)

    @Test
    fun `dice at rest show their values on the top side`() =
        capture("dice/throw_rest.png", mixed, listOf(3, 5, 8, 10, 11, 17, 100), 9f)

    @Test
    fun `a full table still shows every value`() =
        capture("dice/throw_full.png", DicePool(Die.entries.associateWith { 20 }), List(140) { it % 4 + 1 }, 9f)

    private fun capture(
        name: String,
        pool: DicePool,
        values: List<Int>,
        seconds: Float,
    ) = captureRoboImage(name) {
        AppTheme {
            Box(Modifier.size(WIDTH.dp, HEIGHT.dp).background(AppPalette.Background)) {
                val dp = LocalDensity.current.density
                val side = dieSize(values.size, WIDTH * dp, HEIGHT * dp, LargestDie.value * dp)
                val space = ThrowSpace(side, WIDTH * dp, HEIGHT * dp, WIDTH * dp / 2, HEIGHT * dp)
                val thrown = throwDice(values.size, space, Random(4))
                DiceThrowCanvas(DiceRoll(pool, values, Instant.fromEpochMilliseconds(0)), thrown, side, { seconds })
            }
        }
    }
}

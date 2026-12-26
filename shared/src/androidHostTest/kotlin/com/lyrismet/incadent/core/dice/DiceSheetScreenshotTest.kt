package com.lyrismet.incadent.core.dice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.sheet_skill_athletics
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.time.Instant

private val AT = Instant.fromEpochMilliseconds(0)

private fun roll(
    pool: DicePool,
    vararg values: Int,
) = DiceRoll(pool, values.toList(), AT)

private val Picked =
    DicePool()
        .stepped(Die.D8, 1)
        .stepped(Die.D6, 2)
        .stepped(Die.D4, 1)
        .withBonus(3)
private val Mixed = DicePool().stepped(Die.D20, 1).stepped(Die.D10, 3)
private val Thrown = roll(Picked, 6, 4, 2, 3)

// the sheet body, the bottom sheet itself opens in its own window the capture does not see
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class DiceSheetScreenshotTest {
    @Test
    fun `the throw tab with its total`() {
        captureRoboImage("dice/dice_roll.png") { Sheet(DiceSheetState(table = DiceTable(Picked, Thrown))) }
    }

    @Test
    fun `the total fades once the dice change`() {
        val table = DiceTable(Picked, Thrown).stepped(Die.D20, 1)
        captureRoboImage("dice/dice_roll_faded.png") { Sheet(DiceSheetState(table = table)) }
    }

    @Test
    fun `five attacks each with the bonus`() {
        val pool = DicePool().stepped(Die.D20, 5).withBonus(10)
        captureRoboImage("dice/dice_roll_d20.png") {
            Sheet(DiceSheetState(table = DiceTable(pool, roll(pool, 13, 5, 18, 2, 9))))
        }
    }

    @Test
    fun `a d20 beside other dice shows two named totals`() {
        captureRoboImage("dice/dice_roll_mixed.png") {
            Sheet(DiceSheetState(table = DiceTable(Mixed, roll(Mixed, 16, 5, 7, 2))))
        }
    }

    @Test
    fun `two d20 beside other dice with a bonus`() {
        val pool = Mixed.stepped(Die.D20, 1).withBonus(3)
        captureRoboImage("dice/dice_roll_mixed_bonus.png") {
            Sheet(DiceSheetState(table = DiceTable(pool, roll(pool, 16, 8, 5, 7, 2))))
        }
    }

    @Test
    fun `a big mixed pool leaves the buttons on the screen`() {
        val pool = DicePool(mapOf(Die.D20 to 20, Die.D6 to 20), 5)
        val values = IntArray(20) { it * 7 % 20 + 1 } + IntArray(20) { it * 5 % 6 + 1 }
        captureRoboImage("dice/dice_roll_mixed_many.png") {
            Sheet(DiceSheetState(table = DiceTable(pool, roll(pool, *values))))
        }
    }

    @Test
    fun `picked dice wait on the table`() {
        captureRoboImage("dice/dice_picked.png") { Sheet(DiceSheetState(table = DiceTable(Picked))) }
    }

    @Test
    fun `many dice make the table grow`() {
        val pool = DicePool().stepped(Die.D6, 16).stepped(Die.D8, 8)
        val values = IntArray(24) { it * 5 % 6 + 1 }
        captureRoboImage("dice/dice_many.png") {
            Sheet(DiceSheetState(table = DiceTable(pool, roll(pool, *values))))
        }
    }

    @Test
    fun `the empty throw tab`() {
        captureRoboImage("dice/dice_empty.png") { Sheet(DiceSheetState()) }
    }

    @Test
    fun `the history tab`() {
        val history =
            listOf(
                DiceHistoryRow(Thrown, 0),
                DiceHistoryRow(roll(DicePool().stepped(Die.D20, 5).withBonus(10), 13, 5, 18, 2, 9), 1),
                DiceHistoryRow(roll(Mixed.withBonus(3), 16, 5, 7, 2), 1),
                DiceHistoryRow(roll(d20Check(5), 12).copy(label = Res.string.sheet_skill_athletics), 1),
                DiceHistoryRow(roll(DicePool().stepped(Die.D20, 1), 14), 1),
                DiceHistoryRow(roll(DicePool().stepped(Die.D6, 2).withBonus(3), 5, 1), 4),
                DiceHistoryRow(roll(DicePool().stepped(Die.D12, 1).withBonus(-2), 7), 75),
            )
        captureRoboImage("dice/dice_history.png") { Sheet(DiceSheetState(tab = DiceTab.HISTORY, history = history)) }
    }

    @Composable
    private fun Sheet(state: DiceSheetState) {
        AppTheme {
            Box(Modifier.background(AppPalette.Surface)) { DiceSheetBody(state) }
        }
    }
}

package com.lyrismet.incadent.core.dice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import com.lyrismet.incadent.core.designsystem.numeral
import kotlin.math.abs
import kotlin.random.Random

private val LowTable = 186.dp
private val HighTable = 364.dp

// a table with more dice than fit in a good size grows, as far as the rest of the sheet leaves room
private val SmallDie = 48.dp
private val RestOfSheet = 480.dp

private const val FADED_ALPHA = 0.4f
private const val MOVE_MILLIS = 220
private const val FINGER = 0.65f
private val TotalSize = 48.sp
private val SeparateTotalSize = 30.sp
private val ManyTotalsSize = 20.sp
private const val MANY_TOTALS = 4
private const val MANY_BESIDE_REST = 2

// longer lists of numbers would push the buttons off the screen, the dice on the table show them anyway
private const val MOST_NUMBERS = 24
private const val MOST_D20_NUMBERS = 10
private const val MOST_NUMBERS_BESIDE = 6
private const val WIDE_PART = 2f
private val TotalHeight = 72.dp
private val TwoTotalsHeight = 104.dp
private val ManyTotalsHeight = 132.dp
private const val LINE_RATIO = 1.25f

/** what lies on the table of the dice sheet, kept above the tabs so the dice are still there after the history */
internal class DiceTray(
    val opened: DiceRoll?,
) {
    var thrown by mutableStateOf<TrayThrow?>(null)
    var seconds by mutableFloatStateOf(0f)
    val waiting = WaitingDice()

    /** the roll whose dice have stopped, null while they fly */
    val landed: DiceRoll? by derivedStateOf { thrown?.takeIf { seconds >= it.path.seconds }?.roll }

    fun skip() {
        thrown?.let { seconds = maxOf(seconds, it.path.seconds) }
    }

    suspend fun play() {
        val start = withFrameNanos { it }
        while (landed == null) withFrameNanos { seconds = maxOf(seconds, throwSeconds(it - start)) }
    }
}

internal class TrayThrow(
    val roll: DiceRoll,
    val path: DiceThrow,
    val side: Float,
    val width: Float,
) {
    fun lying(seconds: Float): Map<TrayDie, DiePose> =
        trayDice(roll.pool).zip(path.dice).associate { (die, thrown) -> die to thrown.poseAt(seconds) }
}

/** the second d6 on the table is D6 with [index] 1 */
internal data class TrayDie(
    val die: Die,
    val index: Int,
)

internal fun trayDice(pool: DicePool): List<TrayDie> =
    pool.counts.flatMap { (die, count) -> List(count) { TrayDie(die, it) } }

/** a place of a waiting die in pixels */
internal class Spot(
    val centre: Offset,
    val side: Float,
)

/** the picked dice in rows, they slide to new places when one comes or goes */
internal class WaitingDice {
    private var from by mutableStateOf(emptyMap<TrayDie, Spot>())
    private var to by mutableStateOf(emptyMap<TrayDie, Spot>())
    private val moved = Animatable(1f)

    /** the throw these dice came back from */
    var after: TrayThrow? = null

    val shown: Map<TrayDie, Spot>
        get() =
            to.mapValues { (die, spot) ->
                // a new die grows on its place
                val start = from[die] ?: Spot(spot.centre, 0f)
                Spot(
                    centre = start.centre + (spot.centre - start.centre) * moved.value,
                    side = start.side + (spot.side - start.side) * moved.value,
                )
            }

    fun under(finger: Offset): Die? =
        shown.entries
            .firstOrNull { (_, spot) ->
                val away = finger - spot.centre
                maxOf(abs(away.x), abs(away.y)) <= spot.side * FINGER
            }?.key
            ?.die

    suspend fun moveTo(
        spots: Map<TrayDie, Spot>,
        start: Map<TrayDie, Spot>,
        still: Boolean,
    ) {
        from = start
        to = spots
        moved.snapTo(if (still) 1f else 0f)
        moved.animateTo(1f, tween(MOVE_MILLIS, easing = FastOutSlowInEasing))
    }
}

/** the size of the table and of the dice on it for one number of dice */
private class TraySize(
    count: Int,
    val width: Float,
    low: Float,
    high: Float,
    largest: Float,
    small: Float,
) {
    val height = if (dieSize(count, width, low, largest) < small) high else low
    val side = dieSize(count, width, height, largest)

    fun rows(pool: DicePool): Map<TrayDie, DiePose> {
        val dice = trayDice(pool)
        return dice.zip(diceInRows(dice.size, width / side, height / side)).toMap()
    }

    fun spots(poses: Map<TrayDie, DiePose>): Map<TrayDie, Spot> =
        poses.mapValues { (_, pose) -> Spot(Offset(pose.x, pose.y) * side, side) }

    fun throwOf(
        roll: DiceRoll,
        lying: Map<TrayDie, DiePose>,
    ): TrayThrow {
        val space = ThrowSpace(side, width, height, 0f, 0f)
        val rows = rows(roll.pool)
        val starts = trayDice(roll.pool).map { lying[it] ?: rows.getValue(it) }
        return TrayThrow(roll, throwDice(starts.size, space, Random(roll.seed), starts), side, width)
    }
}

/** the table where dice are gathered, thrown and stay lying with the total under them */
@Composable
internal fun DiceTrayUi(
    table: DiceTable,
    tray: DiceTray,
    onRemove: (Die) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            // no clip, a die that jumps high flies over the edge of the table
            .background(AppPalette.NavBar, AppShapes.Card)
            .border(1.dp, AppPalette.Border, AppShapes.Card),
    ) {
        TrayTable(table, tray, onRemove)
        // room for the total is kept from the start, so the sheet does not move when the dice stop
        val manyD20 = (table.pool.counts[Die.D20] ?: 0) > MOST_D20_NUMBERS
        val room =
            when {
                table.pool.rest == null -> if (manyD20) TwoTotalsHeight else TotalHeight
                manyD20 -> ManyTotalsHeight
                else -> TwoTotalsHeight
            }
        Box(Modifier.fillMaxWidth().heightIn(min = room), contentAlignment = Alignment.BottomStart) {
            tray.landed?.let { TrayTotal(it, Modifier.alpha(if (table.faded) FADED_ALPHA else 1f)) }
        }
    }
}

/** the sizes the table takes on this screen */
private class TraySizes(
    val width: Float,
    private val high: Float,
    private val density: Density,
) {
    fun of(pool: DicePool): TraySize =
        with(density) {
            TraySize(pool.counts.values.sum(), width, LowTable.toPx(), high, LargestDie.toPx(), SmallDie.toPx())
        }
}

@Composable
private fun TrayTable(
    table: DiceTable,
    tray: DiceTray,
    onRemove: (Die) -> Unit,
) {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize.height
    val high = with(density) { (window.toDp() - RestOfSheet).coerceIn(LowTable, HighTable).toPx() }
    BoxWithConstraints {
        val sizes =
            remember(constraints.maxWidth, high, density) { TraySizes(constraints.maxWidth.toFloat(), high, density) }
        val size = remember(table.pool.counts, sizes) { sizes.of(table.pool) }
        // dice of the last throw lie where they stopped until other dice are picked
        val thrown = tray.thrown?.takeIf { it.roll.pool.counts == table.pool.counts && it.width == size.width }
        ThrowOnRoll(table, tray, sizes) { thrown?.lying(tray.seconds) ?: size.rows(table.pool) }
        val height by animateDpAsState(
            with(density) { size.height.toDp() },
            if (LocalReduceMotion.current) snap() else tween(MOVE_MILLIS, easing = FastOutSlowInEasing),
        )
        val remove by rememberUpdatedState(onRemove)
        Box(
            Modifier.fillMaxWidth().height(height).pointerInput(thrown) {
                detectTapGestures { finger ->
                    if (thrown != null) tray.skip() else tray.waiting.under(finger)?.let { remove(it) }
                }
            },
        ) {
            if (thrown != null) {
                DiceThrowCanvas(thrown.roll, thrown.path, thrown.side, { tray.seconds }, faded = table.faded)
            } else {
                GatherInRows(table.pool, tray, sizes)
                WaitingDiceCanvas(table.pool, size.side) { tray.waiting.shown }
            }
        }
    }
}

/** throws the dice from where they are now when the table gets a new roll, a roll seen before just lies there */
@Composable
private fun ThrowOnRoll(
    table: DiceTable,
    tray: DiceTray,
    sizes: TraySizes,
    lying: () -> Map<TrayDie, DiePose>,
) {
    val still = LocalReduceMotion.current
    val lyingNow by rememberUpdatedState(lying)
    LaunchedEffect(table.last, sizes.width) {
        val roll = table.last
        val before = tray.thrown
        if (roll == null) {
            tray.thrown = null
        } else if (before?.roll == roll && before.width == sizes.width) {
            tray.skip()
        } else {
            val next = sizes.of(roll.pool).throwOf(roll, lyingNow())
            val rests = still || roll == tray.opened || before?.roll == roll
            tray.seconds = if (rests) next.path.seconds else 0f
            tray.thrown = next
            tray.play()
        }
    }
}

/** moves the picked dice to their rows, the dice of a throw come back from where they lay */
@Composable
private fun GatherInRows(
    pool: DicePool,
    tray: DiceTray,
    sizes: TraySizes,
) {
    val still = LocalReduceMotion.current
    LaunchedEffect(pool.counts, sizes) {
        val last = tray.thrown
        val waiting = tray.waiting
        val from =
            if (last == null || last === waiting.after) {
                waiting.shown
            } else {
                sizes.of(last.roll.pool).spots(last.lying(tray.seconds))
            }
        waiting.after = last
        val size = sizes.of(pool)
        waiting.moveTo(size.spots(size.rows(pool)), from, still)
    }
}

@Composable
private fun TrayTotal(
    roll: DiceRoll,
    modifier: Modifier = Modifier,
) {
    val inside = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    val separate = roll.d20Results
    val rest = roll.rest
    if (separate == null) {
        Row(
            inside,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BigNumber(roll.total.toString(), TotalSize)
            roll.numbers?.takeIf { roll.values.size <= MOST_NUMBERS }?.let {
                Text(
                    text = it,
                    modifier = Modifier.weight(1f),
                    color = AppPalette.TextMuted,
                    fontSize = AppFontSize.Medium,
                    textAlign = TextAlign.End,
                )
            }
        }
    } else if (rest != null) {
        val many = (roll.pool.counts[Die.D20] ?: 0) > MANY_BESIDE_REST
        TwoTotals(
            roll,
            rest,
            if (many) ManyTotalsSize else SeparateTotalSize,
            AppPalette.TextHeading,
            inside,
            MOST_NUMBERS_BESIDE,
        )
    } else {
        Column(inside) {
            val many = (roll.pool.counts[Die.D20] ?: 0) > MANY_TOTALS
            BigNumber(separate, if (many) ManyTotalsSize else SeparateTotalSize)
            // without a bonus the d20 show the very same numbers
            if (roll.pool.bonus != 0 && roll.values.size <= MOST_D20_NUMBERS) {
                roll.d20Numbers?.let {
                    Text(bonusToEach(it, roll.pool.bonus), color = AppPalette.TextMuted, fontSize = AppFontSize.Medium)
                }
            }
        }
    }
}

/** the d20 of a [roll] and the sum of its other dice side by side, up to [mostNumbers] dice are listed one by one */
@Composable
internal fun TwoTotals(
    roll: DiceRoll,
    rest: DiceRoll,
    size: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    mostNumbers: Int = Int.MAX_VALUE,
) {
    val bonus = roll.pool.bonus
    val d20 = roll.pool.counts[Die.D20] ?: 0
    val shown = roll.d20Numbers.orEmpty()
    val d20Line =
        when {
            bonus == 0 || d20 > mostNumbers -> null
            d20 == 1 -> joinWithBonus(listOf(shown), bonus)
            else -> bonusToEach(shown, bonus)
        }
    val restLine = rest.numbers?.takeIf { rest.values.size <= mostNumbers }
    val d20Part = if (d20 > MANY_TOTALS) WIDE_PART else 1f
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        NamedTotal(roll.pool.d20Formula, roll.d20Results.orEmpty(), d20Line, size, color, Modifier.weight(d20Part))
        NamedTotal(rest.pool.formula, rest.total.toString(), restLine, size, color, Modifier.weight(1f))
    }
}

@Composable
private fun NamedTotal(
    dice: String,
    total: String,
    numbers: String?,
    size: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
) = Column(modifier) {
    Text(dice, color = AppPalette.TextMuted, fontSize = AppFontSize.Medium)
    BigNumber(total, size, color)
    numbers?.let { Text(it, color = AppPalette.TextMuted, fontSize = AppFontSize.Medium) }
}

@Composable
private fun BigNumber(
    text: String,
    size: TextUnit,
    color: Color = AppPalette.TextHeading,
) = Text(
    text = text,
    color = color,
    style = AppText.numeral(size).copy(lineHeight = size * LINE_RATIO),
)

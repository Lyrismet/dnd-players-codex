package com.lyrismet.incadent.core.dice

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.centeredLine
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppStepper
import com.lyrismet.incadent.core.designsystem.component.AppTitleSubtitle
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.icons.DieIcon
import com.lyrismet.incadent.core.designsystem.numeral
import com.lyrismet.incadent.core.format.joinWithDot
import com.lyrismet.incadent.core.format.signed
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.dice_bonus
import incadent.shared.generated.resources.dice_bonus_each_line
import incadent.shared.generated.resources.dice_bonus_hint_each
import incadent.shared.generated.resources.dice_bonus_hint_mixed
import incadent.shared.generated.resources.dice_bonus_hint_total
import incadent.shared.generated.resources.dice_bonus_less
import incadent.shared.generated.resources.dice_bonus_more
import incadent.shared.generated.resources.dice_die_less
import incadent.shared.generated.resources.dice_die_more
import incadent.shared.generated.resources.dice_history_clear
import incadent.shared.generated.resources.dice_history_empty
import incadent.shared.generated.resources.dice_hours_ago
import incadent.shared.generated.resources.dice_just_now
import incadent.shared.generated.resources.dice_minutes_ago
import incadent.shared.generated.resources.dice_reset
import incadent.shared.generated.resources.dice_roll
import incadent.shared.generated.resources.dice_tab_history
import incadent.shared.generated.resources.dice_tab_roll
import incadent.shared.generated.resources.dice_title
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_IN_HOUR = 60
private val HistoryTotalSize = 28.sp
private val HistoryTwoTotalsSize = 20.sp

/** renders the dice sheet with its throw and history tabs */
@Composable
fun DiceSheetUi(state: DiceSheetState) {
    AppBottomSheet(onDismissRequest = { state.eventSink(DiceEvent.Closed) }) { DiceSheetBody(state) }
}

// the content without the window of the sheet, a screenshot test captures it on its own
@Composable
internal fun DiceSheetBody(state: DiceSheetState) {
    val send = state.eventSink
    val tray = remember { DiceTray(state.table.last) }
    AppSheetColumn(
        scroll = true,
        header = {
            AppSheetHeader(
                title = stringResource(Res.string.dice_title),
                onClose = { send(DiceEvent.Closed) },
            )
        },
    ) {
        AppSegmentedTabs(
            tabs =
                listOf(
                    SegmentedTab(DiceTab.ROLL, stringResource(Res.string.dice_tab_roll)),
                    SegmentedTab(
                        DiceTab.HISTORY,
                        stringResource(Res.string.dice_tab_history),
                        state.history.size.takeIf { it > 0 },
                    ),
                ),
            selected = state.tab,
            onSelect = { send(DiceEvent.TabSelected(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        when (state.tab) {
            DiceTab.ROLL -> RollTab(state.table, tray, send)
            DiceTab.HISTORY -> HistoryTab(state.history, send)
        }
    }
}

@Composable
private fun ColumnScope.RollTab(
    table: DiceTable,
    tray: DiceTray,
    send: (DiceEvent) -> Unit,
) {
    DiceTrayUi(table, tray, onRemove = { send(DiceEvent.DieStepped(it, -1)) })
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Die.entries.forEach { die -> DieButton(die, table.pool.counts[die] ?: 0, send, Modifier.weight(1f)) }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        val pool = table.pool
        AppTitleSubtitle(
            title = stringResource(Res.string.dice_bonus),
            subtitle =
                stringResource(
                    when {
                        pool.rest != null -> Res.string.dice_bonus_hint_mixed
                        pool.separateD20 -> Res.string.dice_bonus_hint_each
                        else -> Res.string.dice_bonus_hint_total
                    },
                ),
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            maxLines = 2,
        )
        AppStepper(
            count = table.pool.bonus,
            countText = table.pool.bonus.signed(),
            onDecrease = { send(DiceEvent.BonusStepped(-1)) },
            onIncrease = { send(DiceEvent.BonusStepped(1)) },
            decreaseDescription = stringResource(Res.string.dice_bonus_less),
            increaseDescription = stringResource(Res.string.dice_bonus_more),
            canIncrease = table.pool.bonus < MAX_DICE_BONUS,
            tiles = true,
            removesAtOne = false,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AppButton(
            text = stringResource(Res.string.dice_reset),
            onClick = { send(DiceEvent.Reset) },
            tone = ButtonTone.Neutral,
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Primary,
            leading = { color -> Text("↺", color = color, fontSize = AppFontSize.Large) },
        )
        AppButton(
            text = stringResource(Res.string.dice_roll),
            onClick = { send(DiceEvent.Rolled) },
            modifier = Modifier.weight(1f),
            variant = ButtonVariant.Solid,
            size = ButtonSize.Primary,
            enabled = !table.pool.isEmpty,
        )
    }
}

/** a press puts one more [die] on the table, a hold takes one back */
@Composable
private fun DieButton(
    die: Die,
    count: Int,
    send: (DiceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picked = count > 0
    val add = stringResource(Res.string.dice_die_more, die.label)
    Box(modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .appCard(
                        shape = AppShapes.Field,
                        background = if (picked) AppPalette.Gold.copy(alpha = 0.08f) else AppPalette.SurfacePopover,
                        border = if (picked) AppPalette.Gold.copy(alpha = 0.55f) else AppPalette.Border,
                    ).combinedClickable(
                        onLongClickLabel = stringResource(Res.string.dice_die_less, die.label),
                        onLongClick = { if (picked) send(DiceEvent.DieStepped(die, -1)) },
                        onClick = { send(DiceEvent.DieStepped(die, 1)) },
                    ).semantics { contentDescription = add },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            DieIcon(
                die.sides,
                tint = if (picked) AppPalette.GoldBright else AppPalette.TextSecondary,
                size = 26.dp,
            )
            Text(
                text = die.label,
                color = if (picked) AppPalette.TextHeading else AppPalette.TextMuted,
                fontSize = AppFontSize.Small,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        if (picked) DieCount(count, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-6).dp))
    }
}

@Composable
private fun DieCount(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .background(AppPalette.Gold, CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            color = AppPalette.Background,
            style = AppText.numeral(AppFontSize.Small, FontWeight.ExtraBold).centeredLine(),
        )
    }
}

@Composable
private fun ColumnScope.HistoryTab(
    rows: List<DiceHistoryRow>,
    send: (DiceEvent) -> Unit,
) {
    if (rows.isEmpty()) {
        Text(
            text = stringResource(Res.string.dice_history_empty),
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            color = AppPalette.TextSecondary,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }
    Column(modifier = Modifier.fillMaxWidth().appCard(shape = AppShapes.Field)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) AppDivider(color = AppPalette.BorderSubtle)
            HistoryRow(row, latest = index == 0)
        }
    }
    AppButton(
        text = stringResource(Res.string.dice_history_clear),
        onClick = { send(DiceEvent.HistoryCleared) },
        modifier = Modifier.align(Alignment.CenterHorizontally),
        tone = ButtonTone.Neutral,
        variant = ButtonVariant.Ghost,
        contentColor = AppPalette.TextMuted,
    )
}

@Composable
private fun HistoryRow(
    row: DiceHistoryRow,
    latest: Boolean,
) {
    val roll = row.roll
    val separate = roll.d20Results
    val rest = roll.rest
    val numbers = separate ?: roll.numbers
    val rolled = if (separate != null) bonusToEach(roll.pool.d20Formula, roll.pool.bonus) else roll.pool.formula
    val formula = joinWithDot(roll.label?.let { stringResource(it) }.orEmpty(), rolled)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // separate attacks have no total, their results take the whole line
        if (separate == null) {
            Box(modifier = Modifier.widthIn(min = 44.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = roll.total.toString(),
                    color = if (latest) AppPalette.TextHeading else AppPalette.TextMuted,
                    style = AppText.numeral(HistoryTotalSize),
                )
            }
        }
        if (rest != null) {
            val color = if (latest) AppPalette.TextHeading else AppPalette.TextMuted
            TwoTotals(roll, rest, HistoryTwoTotalsSize, color, Modifier.weight(1f))
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = numbers ?: formula,
                    color = if (latest) AppPalette.TextPrimary else AppPalette.TextMuted,
                    fontSize = AppFontSize.Medium,
                )
                if (numbers != null) {
                    Text(text = formula, color = AppPalette.TextSecondary, fontSize = AppFontSize.Small)
                }
            }
        }
        Text(text = ageLabel(row.minutesAgo), color = AppPalette.TextSecondary, fontSize = AppFontSize.Small)
    }
}

// "5d20, к каждому +10", separate d20 each get the bonus
@Composable
internal fun bonusToEach(
    line: String,
    bonus: Int,
): String = if (bonus == 0) line else stringResource(Res.string.dice_bonus_each_line, line, bonus.signed())

@Composable
private fun ageLabel(minutes: Long): String =
    when {
        minutes < 1 -> stringResource(Res.string.dice_just_now)
        minutes < MINUTES_IN_HOUR -> stringResource(Res.string.dice_minutes_ago, minutes)
        else -> stringResource(Res.string.dice_hours_ago, minutes / MINUTES_IN_HOUR)
    }

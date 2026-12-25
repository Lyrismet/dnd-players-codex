package com.lyrismet.incadent.core.dice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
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

private const val FADED_ALPHA = 0.4f
private const val MINUTES_IN_HOUR = 60
private val ResultSize = 48.sp
private val SeparateResultSize = 30.sp
private val HistoryTotalSize = 28.sp

/** renders the dice sheet with its throw and history tabs */
@Composable
fun DiceSheetUi(state: DiceSheetState) {
    AppBottomSheet(onDismissRequest = { state.eventSink(DiceEvent.Closed) }) { DiceSheetBody(state) }
}

// the content without the window of the sheet, a screenshot test captures it on its own
@Composable
internal fun DiceSheetBody(state: DiceSheetState) {
    val send = state.eventSink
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
            DiceTab.ROLL -> RollTab(state.table, send)
            DiceTab.HISTORY -> HistoryTab(state.history, send)
        }
    }
}

@Composable
private fun ColumnScope.RollTab(
    table: DiceTable,
    send: (DiceEvent) -> Unit,
) {
    val throwing = rememberDiceThrowing(table.last)
    throwing.landed?.let {
        // the total of the throw before is out of date while new dice fly
        val outdated = table.faded || it != table.last
        ResultCard(it, Modifier.alpha(if (outdated) FADED_ALPHA else 1f))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Die.entries.forEach { die -> DieRow(die, table.pool.counts[die] ?: 0, send) }
    }
    AppDivider(color = AppPalette.BorderSubtle)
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
    Box {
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
                modifier = Modifier.weight(1f).throwsFrom(throwing),
                variant = ButtonVariant.Solid,
                size = ButtonSize.Primary,
                enabled = !table.pool.isEmpty,
            )
        }
        DiceThrowOverlay(throwing)
    }
}

@Composable
private fun ResultCard(
    roll: DiceRoll,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .appCard(shape = AppShapes.Field, border = AppPalette.Gold.copy(alpha = 0.6f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val separate = roll.d20Results
        Text(
            text = separate ?: roll.total.toString(),
            color = AppPalette.TextHeading,
            style = AppText.numeral(if (separate != null) SeparateResultSize else ResultSize),
            textAlign = TextAlign.Center,
        )
        val shown = if (separate != null) roll.d20Numbers?.let { bonusToEach(it, roll.pool.bonus) } else roll.numbers
        shown?.let {
            Text(text = it, color = AppPalette.TextMuted, fontSize = AppFontSize.Medium, textAlign = TextAlign.Center)
        }
        roll.restLine?.let {
            Text(text = it, color = AppPalette.TextPrimary, fontSize = AppFontSize.Medium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun DieRow(
    die: Die,
    count: Int,
    send: (DiceEvent) -> Unit,
) {
    val picked = count > 0
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DieIcon(die.sides, tint = if (picked) AppPalette.GoldBright else AppPalette.TextTertiary)
        Text(
            text = die.label,
            modifier = Modifier.weight(1f),
            color = if (picked) AppPalette.TextPrimary else AppPalette.TextSecondary,
            fontSize = AppFontSize.Large,
            fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Medium,
        )
        AppStepper(
            count = count,
            onDecrease = { send(DiceEvent.DieStepped(die, -1)) },
            onIncrease = { send(DiceEvent.DieStepped(die, 1)) },
            decreaseDescription = stringResource(Res.string.dice_die_less, die.label),
            increaseDescription = stringResource(Res.string.dice_die_more, die.label),
            canIncrease = count < MAX_DICE_OF_A_KIND,
            tiles = true,
            removesAtOne = false,
            plusOnlyAtZero = true,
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
    val numbers = separate?.let { listOfNotNull(it, roll.restLine).joinToString(" · ") } ?: roll.numbers
    val rolled =
        if (separate != null) {
            listOfNotNull(
                bonusToEach(roll.pool.d20Formula, roll.pool.bonus),
                roll.pool.rest?.formula,
            ).joinToString(" · ")
        } else {
            roll.pool.formula
        }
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
        Text(text = ageLabel(row.minutesAgo), color = AppPalette.TextSecondary, fontSize = AppFontSize.Small)
    }
}

// "5d20, к каждому +10", separate d20 each get the bonus
@Composable
private fun bonusToEach(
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

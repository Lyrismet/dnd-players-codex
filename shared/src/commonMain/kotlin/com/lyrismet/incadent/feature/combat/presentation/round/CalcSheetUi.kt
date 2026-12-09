package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppLineHeight
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppSegmentedTabs
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.FormFieldLabel
import com.lyrismet.incadent.core.designsystem.component.NumberPadAction
import com.lyrismet.incadent.core.designsystem.component.NumberPadActions
import com.lyrismet.incadent.core.designsystem.component.NumberPadKeyGrid
import com.lyrismet.incadent.core.designsystem.component.SegmentedTab
import com.lyrismet.incadent.core.designsystem.component.SelectablePill
import com.lyrismet.incadent.core.designsystem.component.SheetCloseButton
import com.lyrismet.incadent.core.designsystem.component.appCard
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.calc_heal_to_max_label
import incadent.shared.generated.resources.combat_calc_done_title
import incadent.shared.generated.resources.combat_calc_done_value
import incadent.shared.generated.resources.combat_calc_more
import incadent.shared.generated.resources.combat_calc_source_title
import org.jetbrains.compose.resources.stringResource

private const val DAMAGE_BORDER_ALPHA = 0.6f
private const val BORDER_ALPHA = 0.5f
private val DamageKeyHeight = 42.dp
private val ValueKeyHeight = 46.dp

/** the colours a mode paints the sheet with: its text, the fill of the apply button and what is written on it */
private class ModeAccent(
    val text: Color,
    val border: Color,
    val fill: Color,
    val onFill: Color,
)

private fun accentOf(mode: CalcMode): ModeAccent =
    when (mode) {
        CalcMode.DAMAGE ->
            ModeAccent(
                mode.tint(),
                AppPalette.Maroon.copy(alpha = DAMAGE_BORDER_ALPHA),
                AppPalette.Maroon,
                Color.White,
            )
        CalcMode.HEAL ->
            ModeAccent(
                mode.tint(),
                AppPalette.Emerald.copy(alpha = BORDER_ALPHA),
                AppPalette.Emerald,
                AppPalette.HealOnFill,
            )
        CalcMode.TEMP ->
            ModeAccent(
                mode.tint(),
                AppPalette.Azure.copy(alpha = BORDER_ALPHA),
                AppPalette.Azure,
                AppPalette.TempOnFill,
            )
        CalcMode.SET ->
            ModeAccent(
                mode.tint(),
                AppPalette.StateGold.copy(alpha = BORDER_ALPHA),
                AppPalette.StateGold,
                AppPalette.Background,
            )
    }

/** the damage and healing calculator: a sum of typed numbers dealt to one or several targets */
@Composable
internal fun CalcSheet(
    calc: CalcState,
    send: (CombatRoundEvent) -> Unit,
) {
    val emit = { event: CalcEvent -> send(CombatRoundEvent.Calc(event)) }
    val accent = accentOf(calc.mode)
    val damage = calc.mode == CalcMode.DAMAGE
    AppBottomSheet(onDismissRequest = { emit(CalcEvent.Closed) }) {
        AppSheetColumn(scroll = true, spacing = 12.dp) {
            CalcHeader(calc, accent, emit)
            if (calc.modes.size > 1) CalcModes(calc, emit)
            if (calc.mode != CalcMode.SET) CalcSourceChips(calc, emit)
            if (calc.done.isNotEmpty()) DoneBlock(calc.done)
            TargetsBlock(calc, emit)
            if (damage) TypeBlock(calc, emit)
            ResultBlock(calc, emit)
            calc.setHeal?.let { SetHealChoice(it, emit) }
            if (calc.keysShown) {
                NumberPadKeyGrid(
                    onDigit = { emit(CalcEvent.Digit(it)) },
                    onBackspace = { emit(CalcEvent.Backspace) },
                    onClear = { emit(CalcEvent.Clear) },
                    onPlus = if (damage) ({ emit(CalcEvent.Plus) }) else null,
                    keyHeight = if (damage) DamageKeyHeight else ValueKeyHeight,
                )
            }
            ApplyRow(calc, accent, emit)
        }
    }
}

@Composable
private fun CalcHeader(
    calc: CalcState,
    accent: ModeAccent,
    emit: (CalcEvent) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = calc.overline,
                color = accent.text,
                fontSize = AppFontSize.Caption,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = calc.title,
                style = MaterialTheme.typography.headlineMedium,
                color = AppPalette.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SheetCloseButton(onClick = { emit(CalcEvent.Closed) }, size = 40.dp)
    }
}

@Composable
private fun CalcModes(
    calc: CalcState,
    emit: (CalcEvent) -> Unit,
) {
    AppSegmentedTabs(
        tabs =
            calc.modes.map {
                SegmentedTab(
                    it,
                    stringResource(it.labelRes()),
                )
            },
        selected = calc.mode,
        onSelect = { emit(CalcEvent.ModeSelected(it)) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CalcSourceChips(
    calc: CalcState,
    emit: (CalcEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FormFieldLabel(stringResource(Res.string.combat_calc_source_title))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            calc.sources.forEach { chip ->
                val tint = RoundColors.side(chip.side)
                Text(
                    text = chip.label,
                    color = if (chip.selected) tint else AppPalette.TextSecondary,
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .appCard(
                                shape = AppShapes.Pill,
                                background = if (chip.selected) tint.copy(alpha = 0.14f) else Color.Transparent,
                                border = if (chip.selected) tint.copy(alpha = 0.5f) else AppPalette.Border,
                                onClick = { emit(CalcEvent.SourceSelected(chip.id)) },
                            ).padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun DoneBlock(done: List<DoneHit>) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(shape = AppShapes.Field, background = AppPalette.Background, border = AppPalette.BorderSubtle)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FormFieldLabel(stringResource(Res.string.combat_calc_done_title))
        done.forEach {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    it.label,
                    color = AppPalette.TextDescription,
                    fontSize = AppFontSize.Body,
                    lineHeight = AppLineHeight.Row,
                    maxLines = 1,
                )
                Text(
                    stringResource(Res.string.combat_calc_done_value, it.damage),
                    color = AppPalette.MaroonBright,
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ApplyRow(
    calc: CalcState,
    accent: ModeAccent,
    emit: (CalcEvent) -> Unit,
) {
    val apply = @Composable { modifier: Modifier ->
        CalcButton(
            calc.applyLabel,
            calc.applyEnabled,
            accent.fill,
            accent.onFill,
            null,
            modifier = modifier,
            onClick = { emit(CalcEvent.Applied) },
        )
    }
    if (calc.mode == CalcMode.DAMAGE) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalcButton(
                text = stringResource(Res.string.combat_calc_more),
                enabled = calc.canMore,
                fill = Color.Transparent,
                onFill = if (calc.canMore) AppPalette.TextPrimary else AppPalette.TextTertiary,
                border = AppPalette.BorderHover,
                modifier = Modifier.weight(1f),
                onClick = { emit(CalcEvent.MoreHit) },
            )
            apply(Modifier.weight(1f))
        }
    } else if (calc.toMax != null) {
        NumberPadActions(toMaxAction(calc.toMax, emit), calc.toMax.note, apply = apply)
    } else {
        apply(Modifier.fillMaxWidth())
    }
}

@Composable
private fun toMaxAction(
    toMax: CalcToMax,
    emit: (CalcEvent) -> Unit,
) = NumberPadAction(
    label = stringResource(Res.string.calc_heal_to_max_label),
    caption = toMax.caption,
    enabled = toMax.enabled,
    onClick = { emit(CalcEvent.HealedToMax) },
)

@Composable
private fun CalcButton(
    text: String,
    enabled: Boolean,
    fill: Color,
    onFill: Color,
    border: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = 50.dp)
                .appCard(
                    shape = AppShapes.Card,
                    background = if (enabled || border != null) fill else AppPalette.SurfaceElevated,
                    border = border,
                    onClick = if (enabled) onClick else null,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled || border != null) onFill else AppPalette.TextTertiary,
            fontSize = AppFontSize.MediumPlus,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SetHealChoice(
    choice: CalcSetHeal,
    emit: (CalcEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(choice.suggestion, color = AppPalette.TextSecondary, fontSize = AppFontSize.Caption)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectablePill(
                text = choice.healLabel,
                selected = choice.asHeal,
                onClick = { emit(CalcEvent.SetHealChosen(true)) },
            )
            SelectablePill(
                text = choice.plainLabel,
                selected = !choice.asHeal,
                onClick = { emit(CalcEvent.SetHealChosen(false)) },
            )
        }
    }
}

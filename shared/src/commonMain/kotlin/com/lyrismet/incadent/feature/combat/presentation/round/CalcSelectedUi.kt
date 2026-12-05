package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppListRow
import com.lyrismet.incadent.core.designsystem.component.AppPopoverPanel
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.PillFill
import com.lyrismet.incadent.core.designsystem.component.PillSize
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.SelectablePill
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.icons.AppIcons
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.presentation.style.DamageTypeShield
import com.lyrismet.incadent.feature.codex.presentation.summary.damageTypeLabels
import com.lyrismet.incadent.feature.combat.domain.model.HitEffect
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.calc_defense_half
import incadent.shared.generated.resources.calc_defense_immunity
import incadent.shared.generated.resources.calc_defense_menu
import incadent.shared.generated.resources.calc_defense_normal
import incadent.shared.generated.resources.calc_defense_resistance
import incadent.shared.generated.resources.calc_defense_strike
import incadent.shared.generated.resources.calc_defense_vulnerability
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val PlateHeight = 38.dp
private const val PLATE_RIM_ALPHA = 0.55f

private val DefenseWords: List<Pair<DamageState, StringResource>> =
    listOf(
        DamageState.NORMAL to Res.string.calc_defense_normal,
        DamageState.RESISTANCE to Res.string.calc_defense_resistance,
        DamageState.IMMUNITY to Res.string.calc_defense_immunity,
        DamageState.VULNERABILITY to Res.string.calc_defense_vulnerability,
    )

/** "УДАР ПО ЦЕЛИ · <цель>": the parts of the hit on the chosen target, its total and the half for a save */
@Composable
internal fun SelectedTarget(
    target: CalcTarget,
    emit: (CalcEvent) -> Unit,
) {
    // nothing typed yet, so there is no hit to show
    if (target.parts.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
        SectionOverline(
            text = stringResource(Res.string.calc_defense_strike),
            color = AppPalette.TextTertiary,
            style = OverlineStyle.Field,
            inlineContent = {
                Text(
                    "· ${target.name}",
                    modifier = Modifier.padding(start = 6.dp),
                    color = AppPalette.TextSecondary,
                    fontSize = AppFontSize.Small,
                    maxLines = 1,
                )
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            PartsLine(target, emit, Modifier.weight(1f))
            SelectablePill(
                text = stringResource(Res.string.calc_defense_half),
                selected = target.half,
                onClick = { emit(CalcEvent.HalfToggled(target.id)) },
                size = PillSize.Small,
                selectedFill = PillFill.GoldTint,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun PartsLine(
    target: CalcTarget,
    emit: (CalcEvent) -> Unit,
    modifier: Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        target.parts.forEachIndexed { index, part ->
            if (index > 0) Sign("+")
            Plate(part) { type, state -> emit(CalcEvent.DefenseChosen(target.id, type, state)) }
        }
        target.result?.let {
            Sign("=")
            Text(
                it,
                color = AppPalette.TextHeading,
                fontSize = AppFontSize.Heading,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun Sign(text: String) {
    Text(text, color = AppPalette.TextTertiary, fontSize = AppFontSize.Large)
}

/** one part of the hit, a typed one opens the menu of the target's defense against its type */
@Composable
private fun Plate(
    part: CalcPart,
    onChosen: (DamageType, DamageState) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val type = part.type
    Box {
        Row(
            modifier =
                Modifier
                    .height(PlateHeight)
                    .appCard(
                        shape = AppShapes.Control,
                        background = AppPalette.Surface,
                        border = part.effect.plateRim(),
                        onClick = type?.let { { open = true } },
                    ).padding(start = if (type != null) 8.dp else 11.dp, end = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            type?.let { CalcShieldMark(CalcShield(it, part.effect), 18.dp) }
            Text(part.text, color = AppPalette.TextPrimary, fontSize = AppFontSize.Large, fontWeight = FontWeight.Bold)
        }
        if (open && type != null) {
            DefenseMenu(type, part.effect.toDamageState(), onDismiss = { open = false }) { state ->
                open = false
                onChosen(type, state)
            }
        }
    }
}

@Composable
private fun DefenseMenu(
    type: DamageType,
    current: DamageState,
    onDismiss: () -> Unit,
    onChosen: (DamageState) -> Unit,
) {
    val below = with(LocalDensity.current) { (PlateHeight + 4.dp).roundToPx() }
    Popup(
        offset = IntOffset(0, below),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AppPopoverPanel(modifier = Modifier.width(240.dp)) {
            SectionOverline(
                text = stringResource(Res.string.calc_defense_menu, damageTypeLabels().getValue(type).uppercase()),
                color = AppPalette.TextTertiary,
                style = OverlineStyle.Field,
                modifier = Modifier.padding(start = 12.dp, top = 6.dp, end = 12.dp, bottom = 4.dp),
            )
            DefenseWords.forEach { (state, word) ->
                val selected = state == current
                AppListRow(
                    title = stringResource(word),
                    modifier =
                        Modifier
                            .clip(AppShapes.Small)
                            .background(if (selected) AppPalette.SurfaceElevated else Color.Transparent)
                            .padding(horizontal = 12.dp),
                    onClick = { onChosen(state) },
                    chevron = false,
                    minHeight = 42.dp,
                    leading = { DamageTypeShield(type, state, width = 20.dp) },
                    trailing = {
                        if (selected) {
                            Icon(AppIcons.Check, null, tint = AppPalette.GoldBright, modifier = Modifier.size(16.dp))
                        } else {
                            Spacer(Modifier.size(16.dp))
                        }
                    },
                )
            }
        }
    }
}

/** the rim of a part tells its defense, as the shield inside does */
private fun HitEffect.plateRim(): Color =
    when (this) {
        HitEffect.FULL -> AppPalette.Border
        HitEffect.HALF -> AppPalette.AmberOutline
        HitEffect.NONE -> AppPalette.TextPrimary.copy(alpha = PLATE_RIM_ALPHA)
        HitEffect.DOUBLE -> AppPalette.MaroonBright.copy(alpha = PLATE_RIM_ALPHA)
    }

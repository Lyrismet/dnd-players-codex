package com.lyrismet.incadent.feature.combat.presentation.simple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppCells
import com.lyrismet.incadent.core.designsystem.component.CellSize
import com.lyrismet.incadent.core.designsystem.component.CellTone
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.numeral
import com.lyrismet.incadent.core.format.orDash
import com.lyrismet.incadent.feature.codex.domain.model.CharacterResource
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.combat.presentation.round.CombatRoundEvent
import com.lyrismet.incadent.feature.combat.presentation.round.MarkTone
import com.lyrismet.incadent.feature.combat.presentation.round.PanelMark
import com.lyrismet.incadent.feature.combat.presentation.round.RoundColors
import com.lyrismet.incadent.feature.me.domain.HitPointMode
import com.lyrismet.incadent.feature.me.domain.isDown
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_mark_remove
import incadent.shared.generated.resources.combat_simple_add_condition
import incadent.shared.generated.resources.me_hp_label
import incadent.shared.generated.resources.me_hp_of_format
import incadent.shared.generated.resources.me_hp_temp_format
import org.jetbrains.compose.resources.stringResource

/** the name, the hit points with their bar and the chips of the own character, as one card */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun StatusCard(state: SimpleCombatState) {
    val send = state.eventSink
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(
                    shape = AppShapes.Card,
                ).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                state.name,
                modifier = Modifier.alignByBaseline(),
                style = MaterialTheme.typography.titleLarge,
                color = AppPalette.TextHeading,
            )
            Text(
                state.characterLine,
                modifier = Modifier.alignByBaseline(),
                style = AppText.footnote,
                color = AppPalette.TextSecondary,
            )
        }
        HitPoints(state.vitals) { send(SimpleCombatEvent.HpOpened(HitPointMode.DAMAGE)) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // marks such as concentration go before the conditions, as in the mockup
            state.tags.sortedBy { it.condition != null }.forEach { tag ->
                MarkChip(tag) {
                    val event =
                        tag.condition?.let { CombatRoundEvent.ConditionToggled(it) }
                            ?: CombatRoundEvent.MarkRemoved(tag.id)
                    send(SimpleCombatEvent.Round(event))
                }
            }
            StatusChip(
                text = stringResource(Res.string.combat_simple_add_condition),
                color = AppPalette.TextMuted,
                fill = Color.Transparent,
                border = AppPalette.BorderHover,
                onClick = { send(SimpleCombatEvent.ConditionsOpened) },
            )
        }
    }
}

/** the heart, "ХИТЫ", the big number over the max, temporary ones on the right and the bar under them */
@Composable
private fun HitPoints(
    vitals: CharacterVitals,
    onClick: () -> Unit,
) {
    val tone = hitPointTone(vitals)
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("♥", modifier = Modifier.alignByBaseline(), fontSize = 15.sp, color = tone)
            Text(
                stringResource(Res.string.me_hp_label).uppercase(),
                modifier = Modifier.alignByBaseline(),
                style = AppText.fieldOverlineStrong.copy(fontSize = 11.5.sp),
                color = AppPalette.TextSecondary,
            )
            Text(
                vitals.hpCurrent.orDash(),
                modifier = Modifier.alignByBaseline(),
                style = AppText.numeral(34.sp, FontWeight.ExtraBold),
                color = AppPalette.TextHeading,
            )
            Text(
                stringResource(Res.string.me_hp_of_format, vitals.hpMax.orDash(vitals.hpMaxApprox)),
                modifier = Modifier.alignByBaseline(),
                fontSize = 15.sp,
                color = AppPalette.TextSecondary,
            )
            Spacer(Modifier.weight(1f))
            if (vitals.tempHp > 0) {
                Text(
                    stringResource(Res.string.me_hp_temp_format, vitals.tempHp),
                    modifier = Modifier.alignByBaseline(),
                    style = MaterialTheme.typography.labelLarge,
                    color = AppPalette.Azure,
                )
            }
        }
        HitPointBar(vitals.hpCurrent ?: 0, vitals.hpMax ?: 0, tone)
    }
}

@Composable
private fun HitPointBar(
    current: Int,
    max: Int,
    color: Color,
) {
    val share = if (max > 0) (current.toFloat() / max).coerceIn(0f, 1f) else 0f
    Row(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(AppPalette.BorderSubtle),
    ) {
        if (share > 0f) Box(Modifier.weight(share).fillMaxHeight().background(color))
        if (share < 1f) Spacer(Modifier.weight(1f - share))
    }
}

// green while whole, the warm wound colour once hit, red at zero
private fun hitPointTone(vitals: CharacterVitals): Color {
    val max = vitals.hpMax
    return when {
        vitals.isDown -> AppPalette.MaroonBright
        max != null && (vitals.hpCurrent ?: 0) < max -> AppPalette.Wound
        else -> AppPalette.EmeraldBright
    }
}

/** a mark or a condition on the character, a press takes it off */
@Composable
private fun MarkChip(
    mark: PanelMark,
    onRemove: () -> Unit,
) {
    val (color, fill, border) =
        when {
            mark.tone == MarkTone.LAST ->
                Triple(
                    AppPalette.GoldBright,
                    AppPalette.Gold.copy(alpha = 0.12f),
                    AppPalette.Gold,
                )
            mark.tone == MarkTone.EXPIRED ->
                Triple(
                    AppPalette.Barely,
                    AppPalette.Enemy.copy(alpha = 0.12f),
                    AppPalette.Enemy,
                )
            mark.condition != null ->
                Triple(
                    AppPalette.Wound,
                    AppPalette.Wound.copy(alpha = 0.10f),
                    AppPalette.Wound.copy(alpha = 0.45f),
                )
            else ->
                RoundColors.chip(mark.chip).let { (fg, _) ->
                    Triple(fg, fg.copy(alpha = 0.12f), fg.copy(alpha = 0.35f))
                }
        }
    val removeLabel = stringResource(Res.string.combat_mark_remove)
    StatusChip(
        mark.label,
        color,
        fill,
        border,
        Modifier.semantics {
            contentDescription = removeLabel
        },
        removable = true,
        onClick = onRemove,
    )
}

@Composable
private fun StatusChip(
    text: String,
    color: Color,
    fill: Color,
    border: Color,
    modifier: Modifier = Modifier,
    removable: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            modifier
                .height(34.dp)
                .appCard(shape = AppShapes.Field, background = fill, border = border, onClick = onClick)
                .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
        if (removable) Text("✕", fontSize = 12.sp, color = AppPalette.TextSecondary)
    }
}

/** each counter as its own card, the name, "1/1" and the gold cells that spend or return a use */
@Composable
internal fun SimpleResources(
    resources: List<CharacterResource>,
    onCellPress: (id: Long, index: Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        resources.forEach { resource ->
            Row(
                modifier = Modifier.fillMaxWidth().appCard(shape = AppShapes.Card).padding(start = 14.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    resource.name,
                    modifier = Modifier.weight(1f),
                    style = AppText.rowTitle,
                    color = AppPalette.TextPrimary,
                )
                Text("${resource.current}/${resource.max}", style = AppText.footnote, color = AppPalette.TextSecondary)
                AppCells(
                    total = resource.max,
                    filled = resource.current,
                    size = CellSize.Medium,
                    tone = CellTone.Gold,
                    onPress = { onCellPress(resource.id, it) },
                )
            }
        }
    }
}

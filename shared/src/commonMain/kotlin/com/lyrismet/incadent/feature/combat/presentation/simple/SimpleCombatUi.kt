package com.lyrismet.incadent.feature.combat.presentation.simple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppLoader
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.AppToast
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.feature.combat.domain.model.ConditionGroup
import com.lyrismet.incadent.feature.combat.presentation.round.CombatRoundEvent
import com.lyrismet.incadent.feature.combat.presentation.round.ConditionChip
import com.lyrismet.incadent.feature.combat.presentation.round.ConditionsBody
import com.lyrismet.incadent.feature.combat.presentation.round.MarkSheetUi
import com.lyrismet.incadent.feature.combat.presentation.round.MarkTags
import com.lyrismet.incadent.feature.combat.presentation.round.RoundHeader
import com.lyrismet.incadent.feature.combat.presentation.round.RoundHpPad
import com.lyrismet.incadent.feature.me.domain.HitPointMode
import com.lyrismet.incadent.feature.me.presentation.spells.SpellListFold
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsBlock
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsEvent
import com.lyrismet.incadent.feature.me.presentation.vitals.MeHitPointsCard
import com.lyrismet.incadent.feature.me.presentation.vitals.ResourceLines
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_simple_add_condition
import incadent.shared.generated.resources.combat_simple_back
import incadent.shared.generated.resources.combat_simple_conditions_title
import incadent.shared.generated.resources.combat_simple_damage
import incadent.shared.generated.resources.combat_simple_heal
import incadent.shared.generated.resources.combat_simple_next
import incadent.shared.generated.resources.combat_simple_reaction
import incadent.shared.generated.resources.combat_simple_reaction_spent
import incadent.shared.generated.resources.combat_simple_resources
import org.jetbrains.compose.resources.stringResource

/** renders the fight of the own character - read at the top, pressed at the bottom */
@Composable
fun SimpleCombatUi(
    state: SimpleCombatState,
    modifier: Modifier = Modifier,
) {
    val send = state.eventSink
    val contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Scaffold(modifier = modifier, contentWindowInsets = contentWindowInsets) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { AppLoader() }
                return@Box
            }
            Column(modifier = Modifier.fillMaxSize()) {
                RoundHeader(round = state.round, onEnd = { send(SimpleCombatEvent.EndRequested) })
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    StatusCard(state)
                    state.magic?.let { magic ->
                        SpellsBlock(
                            state = magic,
                            send = { send(SimpleCombatEvent.Spells(it)) },
                            fold = SpellListFold(state.spellsOpen) { send(SimpleCombatEvent.SpellsToggled) },
                        )
                    }
                    if (state.resources.isNotEmpty()) {
                        SectionOverline(
                            text = stringResource(Res.string.combat_simple_resources).uppercase(),
                            color = AppPalette.TextTertiary,
                            style = OverlineStyle.Field,
                        )
                        ResourceLines(
                            state.resources,
                            onCellPress = { id, index ->
                                send(SimpleCombatEvent.Spells(SpellsEvent.CellPressed(id, index)))
                            },
                        )
                    }
                }
                ActionPanel(state)
            }
            AppToast(text = state.toast?.text, modifier = floatingBarAnchor())
        }
    }
    SimpleSheets(state)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun StatusCard(state: SimpleCombatState) {
    val send = state.eventSink
    val round = { event: CombatRoundEvent -> send(SimpleCombatEvent.Round(event)) }
    Column(
        modifier = Modifier.fillMaxWidth().appCard(shape = AppShapes.Card).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
        MeHitPointsCard(state.vitals, { send(SimpleCombatEvent.HpOpened(HitPointMode.DAMAGE)) })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            MarkTags(state.tags, round)
            ConditionChip(stringResource(Res.string.combat_simple_add_condition), false, ConditionGroup.EFFECT) {
                send(SimpleCombatEvent.ConditionsOpened)
            }
        }
    }
}

/** the bar pinned over the tabs with the hit points, the reaction and the round */
@Composable
private fun ActionPanel(state: SimpleCombatState) {
    val send = state.eventSink
    Column(modifier = Modifier.fillMaxWidth().background(AppPalette.SurfaceFooter)) {
        AppDivider(color = AppPalette.BorderSubtle)
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    text = stringResource(Res.string.combat_simple_damage),
                    onClick = { send(SimpleCombatEvent.HpOpened(HitPointMode.DAMAGE)) },
                    modifier = Modifier.weight(1f),
                    tone = ButtonTone.Maroon,
                    size = ButtonSize.Medium,
                )
                AppButton(
                    text = stringResource(Res.string.combat_simple_heal),
                    onClick = { send(SimpleCombatEvent.HpOpened(HitPointMode.HEAL)) },
                    modifier = Modifier.weight(1f),
                    tone = ButtonTone.Emerald,
                    size = ButtonSize.Medium,
                )
                ReactionButton(state.reactionAvailable, Modifier.weight(1f)) {
                    send(SimpleCombatEvent.ReactionToggled)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val backLabel = stringResource(Res.string.combat_simple_back)
                AppButton(
                    text = "‹",
                    onClick = { send(SimpleCombatEvent.PreviousRound) },
                    modifier = Modifier.width(56.dp).semantics { contentDescription = backLabel },
                    tone = ButtonTone.Neutral,
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.Medium,
                    enabled = state.canGoBack,
                )
                AppButton(
                    text = stringResource(Res.string.combat_simple_next, state.round + 1),
                    onClick = { send(SimpleCombatEvent.NextRound) },
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Solid,
                    size = ButtonSize.Medium,
                )
            }
        }
    }
}

/** lit while the reaction of the round is still there, a spent one is struck through and gives it back on a press */
@Composable
private fun ReactionButton(
    available: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val spentLabel = stringResource(Res.string.combat_simple_reaction_spent)
    AppButton(
        text = stringResource(Res.string.combat_simple_reaction),
        onClick = onClick,
        modifier = if (available) modifier else modifier.semantics { contentDescription = spentLabel },
        tone = if (available) ButtonTone.Gold else ButtonTone.Neutral,
        variant = if (available) ButtonVariant.Tinted else ButtonVariant.Ghost,
        size = ButtonSize.Medium,
        textDecoration = if (available) null else TextDecoration.LineThrough,
    )
}

@Composable
private fun SimpleSheets(state: SimpleCombatState) {
    val send = state.eventSink
    val round = { event: CombatRoundEvent -> send(SimpleCombatEvent.Round(event)) }
    state.hpPad?.let {
        val title = if (it.mode == HitPointMode.HEAL) Res.string.combat_simple_heal else Res.string.combat_simple_damage
        RoundHpPad(it.pad, round, overline = stringResource(title))
    }
    if (state.conditionsOpen) {
        val close = { send(SimpleCombatEvent.ConditionsClosed) }
        AppBottomSheet(onDismissRequest = close) {
            AppSheetColumn(
                scroll = true,
                header = {
                    AppSheetHeader(title = stringResource(Res.string.combat_simple_conditions_title), onClose = close)
                },
            ) {
                ConditionsBody(state.tags, state.conditions, state.customs, round)
            }
        }
    }
    state.markSheet?.let { MarkSheetUi(it, round) }
}

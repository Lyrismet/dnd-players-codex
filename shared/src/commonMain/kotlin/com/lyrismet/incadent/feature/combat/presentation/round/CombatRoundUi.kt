package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppLineHeight
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.centeredLine
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppHelpHint
import com.lyrismet.incadent.core.designsystem.component.AppLoader
import com.lyrismet.incadent.core.designsystem.component.AppToast
import com.lyrismet.incadent.core.designsystem.component.ButtonTone
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.floatingBarAnchor
import com.lyrismet.incadent.core.dice.DiceSheetUi
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomMarkScreen
import com.lyrismet.incadent.feature.codex.presentation.form.ClassSelectSheet
import com.lyrismet.incadent.feature.codex.presentation.form.CodexEntryFormSheet
import com.lyrismet.incadent.feature.codex.presentation.form.FormDensity
import com.lyrismet.incadent.feature.combat.domain.round.gameTime
import com.lyrismet.incadent.feature.combat.presentation.prep.CombatPrepEvent
import com.lyrismet.incadent.feature.combat.presentation.prep.FoeSearchSheet
import com.slack.circuit.foundation.CircuitContent
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_round_all_clear
import incadent.shared.generated.resources.combat_round_current
import incadent.shared.generated.resources.combat_round_end
import incadent.shared.generated.resources.combat_round_next
import incadent.shared.generated.resources.combat_round_overline
import incadent.shared.generated.resources.combat_round_previous
import incadent.shared.generated.resources.combat_round_stop
import incadent.shared.generated.resources.combat_round_stop_hint
import incadent.shared.generated.resources.combat_round_sum_up
import incadent.shared.generated.resources.combat_round_title
import incadent.shared.generated.resources.combat_summary_button
import incadent.shared.generated.resources.combat_time_hint_body
import incadent.shared.generated.resources.combat_time_hint_title
import incadent.shared.generated.resources.combat_time_minutes
import incadent.shared.generated.resources.combat_time_minutes_seconds
import incadent.shared.generated.resources.combat_time_seconds
import org.jetbrains.compose.resources.stringResource

private const val PANEL_SHARE = 0.58f
private const val MENU_OFFSET_Y = 120

@Composable
fun CombatRoundUi(
    state: CombatRoundState,
    modifier: Modifier = Modifier,
) {
    val send = state.eventSink
    var focusTick by remember { mutableIntStateOf(0) }
    val contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Scaffold(modifier = modifier, contentWindowInsets = contentWindowInsets) { contentPadding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { AppLoader() }
                return@BoxWithConstraints
            }
            Column(modifier = Modifier.fillMaxSize()) {
                DetailedHeader(state) { focusTick++ }
                if (state.allClear) AllClearBanner { send(CombatRoundEvent.EndRequested(EndKind.FINISH)) }
                RoundList(state, focusTick, Modifier.weight(1f))
                state.panel?.takeUnless { state.queueEditing }?.let {
                    RoundPanelUi(
                        it,
                        state.tab,
                        this@BoxWithConstraints.maxHeight * PANEL_SHARE,
                        send,
                    )
                }
            }
            AppToast(text = state.toast?.text, modifier = floatingBarAnchor())
        }
    }
    state.search?.let { search ->
        FoeSearchSheet(
            search,
        ) { event -> if (event is CombatPrepEvent.SearchEvent) send(CombatRoundEvent.Search(event)) }
    }
    state.hpPad?.let { RoundHpPad(it, send) }
    state.entryForm?.let { form ->
        CodexEntryFormSheet(form, toast = null, density = FormDensity.Compact, kinds = state.formKinds) {
            send(CombatRoundEvent.EntryForm(it))
        }
    }
    state.calc?.let { CalcSheet(it, send) }
    state.summary?.let { SummarySheet(it, send) }
    state.dice?.let { DiceSheetUi(it) }
    state.promotion?.let { PromotionSheetUi(it, send) }
    FieldSheets(state, send)
    state.classSheet?.let {
        ClassSelectSheet(
            it,
            onChoose = { characterClass, subclass -> send(CombatRoundEvent.ClassChosen(characterClass, subclass)) },
            onDismiss = { send(CombatRoundEvent.ClassClosed) },
        )
    }
    state.linkSheet?.let { LinkSheetUi(it, send) }
}

/** the time in the fiction, it moves only when the round changes */
@Composable
private fun RoundTimer(
    round: Int,
    modifier: Modifier = Modifier,
) {
    val time = gameTime(round)
    val text =
        when {
            time.minutes == 0 -> stringResource(Res.string.combat_time_seconds, time.seconds)
            time.seconds == 0 -> stringResource(Res.string.combat_time_minutes, time.minutes)
            else -> stringResource(Res.string.combat_time_minutes_seconds, time.minutes, time.seconds)
        }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        SectionOverline(
            text = stringResource(Res.string.combat_round_overline, text),
            color = AppPalette.MaroonBright,
            inlineContent = {
                AppHelpHint(
                    title = stringResource(Res.string.combat_time_hint_title),
                    body = stringResource(Res.string.combat_time_hint_body),
                )
            },
        )
    }
}

/** the timer and "Завершить бой" with an optional [menu], the round with an optional [trailing] button, then [below] */
@Composable
internal fun RoundHeader(
    round: Int,
    onEnd: () -> Unit,
    menu: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    below: @Composable () -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).defaultMinSize(minHeight = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundTimer(round, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                AppButton(
                    text = stringResource(Res.string.combat_round_end),
                    onClick = onEnd,
                    height = 36.dp,
                )
                menu?.invoke()
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 2.dp, end = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // the timer row has no room for the mark on a narrow phone, here it wraps under a long title
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.combat_round_title, round),
                    style = MaterialTheme.typography.displayLarge,
                    color = AppPalette.TextHeading,
                )
                CircuitContent(RoomMarkScreen)
            }
            trailing?.invoke()
        }
        below()
    }
}

@Composable
private fun DetailedHeader(
    state: CombatRoundState,
    onCurrentClick: () -> Unit,
) {
    val send = state.eventSink
    RoundHeader(
        round = state.round,
        onEnd = { send(CombatRoundEvent.EndRequested(EndKind.FINISH)) },
        menu = { MenuButton(state.menuOpen, send) },
        trailing =
            state.roundDamage?.let {
                { SummaryButton(it) { send(CombatRoundEvent.Summary(SummaryEvent.Opened)) } }
            },
    ) {
        if (state.queueEditing) {
            QueueEditCard(state, Modifier.padding(start = 12.dp, top = 10.dp, end = 12.dp))
        } else {
            TurnCard(state, onCurrentClick, Modifier.padding(start = 12.dp, top = 10.dp, end = 12.dp))
        }
    }
}

@Composable
private fun MenuButton(
    open: Boolean,
    send: (CombatRoundEvent) -> Unit,
) {
    Box {
        Text(
            text = "⋯",
            color = AppPalette.TextDescription,
            fontSize = AppFontSize.Heading,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .size(width = 44.dp, height = 36.dp)
                    .appCard(shape = AppShapes.Control, background = Color.Transparent, border = AppPalette.BorderHover)
                    .clickable { send(CombatRoundEvent.MenuToggled) }
                    .padding(top = 3.dp),
        )
        if (open) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, MENU_OFFSET_Y),
                onDismissRequest = { send(CombatRoundEvent.MenuToggled) },
            ) {
                MenuCard { send(CombatRoundEvent.EndRequested(EndKind.STOP)) }
            }
        }
    }
}

@Composable
private fun MenuCard(onStop: () -> Unit) {
    Column(
        modifier =
            Modifier
                .size(width = 220.dp, height = 64.dp)
                .appCard(
                    shape = AppShapes.Card,
                    background = AppPalette.SurfacePopover,
                    border = AppPalette.BorderPopover,
                ).clickable(onClick = onStop)
                .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.combat_round_stop),
            color = AppPalette.MaroonBright,
            fontSize = AppFontSize.Medium,
            lineHeight = AppLineHeight.Row,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            stringResource(Res.string.combat_round_stop_hint),
            color = AppPalette.TextSecondary,
            fontSize = AppFontSize.Caption,
            lineHeight = AppLineHeight.Row,
        )
    }
}

@Composable
private fun TurnCard(
    state: CombatRoundState,
    onNameClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .appCard(shape = AppShapes.Card, background = AppPalette.SurfaceVariant)
                .padding(start = 14.dp, top = 6.dp, end = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaceTile(state.currentBadge, current = true, pending = state.currentPending, onClick = null)
        Column(modifier = Modifier.weight(1f).clickable(onClick = onNameClick)) {
            Text(
                text = stringResource(Res.string.combat_round_current, state.currentName),
                color = AppPalette.GoldBright,
                fontSize = AppFontSize.MediumPlus,
                lineHeight = AppLineHeight.Row,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                state.hostile,
                color = AppPalette.TextSecondary,
                fontSize = AppFontSize.Small,
                lineHeight = AppLineHeight.Row,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            TurnArrow(
                glyph = "‹",
                description = stringResource(Res.string.combat_round_previous),
                width = 44.dp,
                enabled = state.canGoBack,
                onClick = { state.eventSink(CombatRoundEvent.PreviousTurn) },
            )
            TurnArrow(
                glyph = "›",
                description = stringResource(Res.string.combat_round_next),
                width = 56.dp,
                filled = true,
                onClick = { state.eventSink(CombatRoundEvent.NextTurn) },
            )
        }
    }
}

@Composable
private fun TurnArrow(
    glyph: String,
    description: String,
    width: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val foreground =
        when {
            filled -> AppPalette.Background
            enabled -> AppPalette.TextPrimary
            else -> AppPalette.BorderHover
        }
    Box(
        modifier =
            modifier
                .size(width = width, height = 44.dp)
                .appCard(
                    shape = RoundedCornerShape(11.dp),
                    background = if (filled) AppPalette.Gold else Color.Transparent,
                    border =
                        if (filled) {
                            null
                        } else if (enabled) {
                            AppPalette.BorderHover
                        } else {
                            AppPalette.BorderSubtle
                        },
                    onClick = onClick.takeIf { enabled },
                ).semantics {
                    contentDescription = description
                    role = Role.Button
                },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = foreground,
            fontSize = if (filled) 22.sp else 20.sp,
            fontWeight = if (filled) FontWeight.Bold else FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
private fun AllClearBanner(onSumUp: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                .appCard(
                    shape = AppShapes.Field,
                    background = AppPalette.Emerald.copy(alpha = 0.12f),
                    border = AppPalette.Emerald.copy(alpha = 0.45f),
                ).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.combat_round_all_clear),
            color = AppPalette.EmeraldBright,
            fontSize = AppFontSize.Body,
            lineHeight = AppLineHeight.Row,
            modifier = Modifier.weight(1f),
        )
        AppButton(
            text = stringResource(Res.string.combat_round_sum_up),
            onClick = onSumUp,
            tone = ButtonTone.Gold,
            variant = ButtonVariant.Solid,
        )
    }
}

@Composable
private fun SummaryButton(
    damage: RoundDamage,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .defaultMinSize(minHeight = 32.dp)
                .appCard(
                    shape = AppShapes.Tile,
                    background = Color.Transparent,
                    border = AppPalette.BorderHover,
                    onClick = onClick,
                ).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.combat_summary_button),
            color = AppPalette.TextDescription,
            style =
                MaterialTheme.typography.labelMedium
                    .copy(fontSize = AppFontSize.SmallPlus, fontWeight = FontWeight.SemiBold)
                    .centeredLine(),
        )
        damage.current?.let {
            Text(
                it,
                color = AppPalette.MaroonBright,
                style =
                    MaterialTheme.typography.labelMedium
                        .copy(fontSize = AppFontSize.Small, fontWeight = FontWeight.Bold)
                        .centeredLine(),
                modifier =
                    Modifier
                        .appCard(
                            AppShapes.Badge,
                            AppPalette.Maroon.copy(alpha = 0.16f),
                            null,
                        ).padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

/** the sheets of the marks and of the features of the chosen participant */
@Composable
private fun FieldSheets(
    state: CombatRoundState,
    send: (CombatRoundEvent) -> Unit,
) {
    state.markSheet?.let { MarkSheetUi(it, send) }
    state.featuresSheet?.let { FeaturesSheetUi(it, send) }
}

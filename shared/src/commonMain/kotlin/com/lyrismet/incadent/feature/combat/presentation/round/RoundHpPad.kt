package com.lyrismet.incadent.feature.combat.presentation.round

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.NumberPadSheet
import com.lyrismet.incadent.feature.combat.presentation.prep.HpPadState
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_hp_apply
import incadent.shared.generated.resources.combat_hp_mode_hp
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RoundHpPad(
    pad: HpPadState,
    send: (CombatRoundEvent) -> Unit,
    overline: String = stringResource(Res.string.combat_hp_mode_hp),
) {
    AppBottomSheet(onDismissRequest = { send(CombatRoundEvent.HpPadClosed) }) { HpPadContent(pad, send, overline) }
}

/** the keypad inside [RoundHpPad], the "+" only on a pad that sums several numbers */
@Composable
internal fun HpPadContent(
    pad: HpPadState,
    send: (CombatRoundEvent) -> Unit,
    overline: String,
) {
    NumberPadSheet(
        overline = overline,
        title = pad.name,
        expr = pad.expr,
        result = pad.result,
        rangeHint = pad.preview,
        applyLabel = stringResource(Res.string.combat_hp_apply),
        applyEnabled = pad.canApply,
        onDigit = { send(CombatRoundEvent.HpDigit(it)) },
        onBackspace = { send(CombatRoundEvent.HpBackspace) },
        onPlus = if (pad.withPlus) ({ send(CombatRoundEvent.HpPlus) }) else null,
        onClear = { send(CombatRoundEvent.HpCleared) },
        onApply = { send(CombatRoundEvent.HpApplied) },
        onClose = { send(CombatRoundEvent.HpPadClosed) },
    )
}

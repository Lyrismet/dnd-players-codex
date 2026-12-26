package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppBottomSheet
import com.lyrismet.incadent.core.designsystem.component.AppButton
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.AppSheetColumn
import com.lyrismet.incadent.core.designsystem.component.AppSheetHeader
import com.lyrismet.incadent.core.designsystem.component.ButtonSize
import com.lyrismet.incadent.core.designsystem.component.ButtonVariant
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.icons.DieIcon
import com.lyrismet.incadent.core.designsystem.numeral
import com.lyrismet.incadent.core.dice.DicePool
import com.lyrismet.incadent.core.dice.DiceRoll
import com.lyrismet.incadent.core.dice.DiceThrowOverlay
import com.lyrismet.incadent.core.dice.DiceThrowing
import com.lyrismet.incadent.core.dice.Die
import com.lyrismet.incadent.core.dice.d20Check
import com.lyrismet.incadent.core.dice.rememberDiceThrowing
import com.lyrismet.incadent.core.dice.throwsFrom
import com.lyrismet.incadent.core.format.signed
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.me_roll_again
import incadent.shared.generated.resources.me_roll_button
import incadent.shared.generated.resources.me_skill_adjustment
import incadent.shared.generated.resources.me_skill_overline
import org.jetbrains.compose.resources.stringResource

/** throws a d20 with the [bonus], the result takes the place of the button until the bonus changes */
@Composable
internal fun CheckRoll(
    bonus: Int?,
    roll: DiceRoll?,
    onRoll: () -> Unit,
) {
    val check = d20Check(bonus)
    val throwing = rememberDiceThrowing(roll)
    Box {
        CheckResult(check, throwing, onRoll)
        DiceThrowOverlay(throwing)
    }
}

@Composable
private fun CheckResult(
    check: DicePool,
    throwing: DiceThrowing,
    onRoll: () -> Unit,
) {
    val landed = throwing.landed
    if (landed?.pool != check) {
        AppButton(
            text = stringResource(Res.string.me_roll_button, check.formula),
            onClick = onRoll,
            modifier = Modifier.fillMaxWidth().throwsFrom(throwing),
            variant = ButtonVariant.Solid,
            size = ButtonSize.Primary,
            leading = { tint -> DieIcon(Die.D20.sides, tint = tint, size = 22.dp) },
        )
        return
    }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(shape = AppShapes.Field, border = AppPalette.Gold.copy(alpha = 0.6f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(landed.total.toString(), style = AppText.numeral(48.sp), color = AppPalette.TextHeading)
            landed.numbers?.let { Text(it, color = AppPalette.TextMuted, fontSize = AppFontSize.Medium) }
        }
        AppButton(
            text = stringResource(Res.string.me_roll_again),
            onClick = onRoll,
            modifier = Modifier.throwsFrom(throwing),
            height = 42.dp,
            leading = { tint -> DieIcon(Die.D20.sides, tint = tint, size = 18.dp) },
        )
    }
}

@Composable
internal fun SkillSheet(
    edit: MeOverlay.SkillEdit,
    send: (OverlayEvent) -> Unit,
) {
    AppBottomSheet(onDismissRequest = { send(OverlayEvent.Closed) }) { SkillSheetBody(edit, send) }
}

// the content without the window of the sheet, a screenshot test captures it on its own
@Composable
internal fun SkillSheetBody(
    edit: MeOverlay.SkillEdit,
    send: (OverlayEvent) -> Unit,
) {
    EditSheetBody(
        overline = stringResource(Res.string.me_skill_overline),
        title = stringResource(edit.skill.nameRes()),
        subtitle = edit.skill.altRes()?.let { stringResource(it) },
        onClose = { send(OverlayEvent.Closed) },
        onDone = { send(OverlayEvent.Applied) },
    ) {
        CheckRoll(edit.bonus, edit.roll) { send(OverlayEvent.Rolled) }
        AppDivider(color = AppPalette.BorderSubtle)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.me_skill_adjustment),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = AppPalette.TextPrimary,
            )
            NumberRow(edit.adjustment, send, signed = true)
        }
        AdjustmentNote(edit.sheet.note(edit.skill), send)
    }
}

@Composable
internal fun SaveSheet(
    save: MeOverlay.Save,
    send: (OverlayEvent) -> Unit,
) {
    AppBottomSheet(onDismissRequest = { send(OverlayEvent.Closed) }) { SaveSheetBody(save, send) }
}

@Composable
internal fun SaveSheetBody(
    save: MeOverlay.Save,
    send: (OverlayEvent) -> Unit,
) {
    AppSheetColumn(
        header = {
            AppSheetHeader(
                title = stringResource(save.ability.saveRes()),
                onClose = { send(OverlayEvent.Closed) },
            )
        },
    ) {
        CheckRoll(save.bonus, save.roll) { send(OverlayEvent.Rolled) }
    }
}

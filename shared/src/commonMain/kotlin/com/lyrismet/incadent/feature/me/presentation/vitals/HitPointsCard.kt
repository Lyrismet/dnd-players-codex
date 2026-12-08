package com.lyrismet.incadent.feature.me.presentation.vitals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.designsystem.component.icons.sheet.SheetIcons
import com.lyrismet.incadent.core.designsystem.numeral
import com.lyrismet.incadent.core.format.orDash
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.me.domain.isDown
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.me_hp_label
import incadent.shared.generated.resources.me_hp_of_format
import incadent.shared.generated.resources.me_hp_temp_format
import incadent.shared.generated.resources.me_hp_zero
import org.jetbrains.compose.resources.stringResource

/** the hit points as current over max with temporary ones and a bar, a press opens the keypad */
@Composable
fun MeHitPointsCard(
    vitals: CharacterVitals,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val down = vitals.isDown
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .appCard(
                    shape = AppShapes.Card,
                    border = if (down) AppPalette.Maroon else AppPalette.BorderSubtle,
                    onClick = onClick,
                ).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                SheetIcons.Heart,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (down) AppPalette.MaroonBright else AppPalette.EmeraldBright,
            )
            Text(
                stringResource(Res.string.me_hp_label).uppercase(),
                style = AppText.fieldOverline,
                color = AppPalette.TextTertiary,
            )
            Text(
                vitals.hpCurrent.orDash(),
                style = AppText.numeral(28.sp),
                color = if (down) AppPalette.MaroonBright else AppPalette.TextHeading,
            )
            Text(
                stringResource(Res.string.me_hp_of_format, vitals.hpMax.orDash(vitals.hpMaxApprox)),
                style = MaterialTheme.typography.bodyMedium,
                color = AppPalette.TextSecondary,
            )
            if (vitals.tempHp > 0) {
                Text(
                    stringResource(Res.string.me_hp_temp_format, vitals.tempHp),
                    modifier =
                        Modifier
                            .clip(
                                AppShapes.Small,
                            ).background(AppPalette.Azure.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = AppPalette.Azure,
                )
            }
            if (down) {
                Text(
                    stringResource(Res.string.me_hp_zero),
                    style = MaterialTheme.typography.labelMedium,
                    color = AppPalette.MaroonBright,
                )
            }
        }
        HitPointsBar(vitals.hpCurrent ?: 0, vitals.hpMax ?: 0, vitals.tempHp)
    }
}

/** the 6dp bar of [current] over [max] with [temp] after it in azure, [fill] colours the hit points */
@Composable
fun HitPointsBar(
    current: Int,
    max: Int,
    temp: Int,
    modifier: Modifier = Modifier,
    fill: Color = AppPalette.EmeraldBright,
) {
    val total = (max + temp).coerceAtLeast(1).toFloat()
    Row(
        modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(AppPalette.BorderSubtle),
    ) {
        if (current > 0) Box(Modifier.weight(current / total).fillMaxHeight().background(fill))
        if (temp > 0) Box(Modifier.weight(temp / total).fillMaxHeight().background(AppPalette.Azure))
        val rest = total - current - temp
        if (rest > 0) Box(Modifier.weight(rest / total).fillMaxHeight())
    }
}

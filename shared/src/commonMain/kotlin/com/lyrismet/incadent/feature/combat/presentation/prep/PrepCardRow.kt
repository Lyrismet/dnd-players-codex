package com.lyrismet.incadent.feature.combat.presentation.prep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.AppTitleSubtitle
import com.lyrismet.incadent.core.designsystem.component.Dot
import com.lyrismet.incadent.core.designsystem.component.appCard

/** a fighter row of the preparation: the side dot, the name and its line, then [trailing] */
@Composable
internal fun PrepCardRow(
    name: String,
    sub: String,
    dot: Color,
    border: Color = dot.copy(alpha = 0.25f),
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .appCard(
                    shape = AppShapes.Field,
                    background = AppPalette.SurfaceVariant,
                    border = border,
                    onClick = onClick,
                ).defaultMinSize(minHeight = 60.dp)
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) { Dot(size = 8.dp, color = dot) }
        PrepRowTitle(name, sub, Modifier.weight(1f))
        trailing()
    }
}

@Composable
@NonRestartableComposable
internal fun PrepRowTitle(
    name: String,
    sub: String,
    modifier: Modifier = Modifier,
) = AppTitleSubtitle(title = name, subtitle = sub, modifier = modifier)

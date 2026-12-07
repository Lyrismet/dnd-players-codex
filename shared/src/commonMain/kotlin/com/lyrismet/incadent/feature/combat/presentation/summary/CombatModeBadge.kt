package com.lyrismet.incadent.feature.combat.presentation.summary

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.IconBadge
import com.lyrismet.incadent.core.designsystem.component.parchmentStrokeIcon
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode

/** the kind of a fight in front of its journal row and its choice in "Какой бой?" - crossed swords or a person */
@Composable
fun CombatModeBadge(
    mode: CombatMode,
    modifier: Modifier = Modifier,
) {
    IconBadge(
        modifier = modifier,
        size = 34.dp,
        shape = AppShapes.Control,
        background = AppPalette.Surface,
        border = AppPalette.Border,
    ) {
        when (mode) {
            CombatMode.DETAILED -> Icon(CrossedSwords, null, Modifier.size(17.dp), tint = AppPalette.Blade)
            CombatMode.SIMPLE -> Icon(Person, null, Modifier.size(17.dp), tint = AppPalette.Azure)
        }
    }
}

private val CrossedSwords: ImageVector =
    parchmentStrokeIcon(
        "CrossedSwords",
        "M4 4l9.5 9.5 M4 4h3.5l9 9 M4 4v3.5l9 9 M14.5 17.5l3 3 M17.5 14.5l3 3",
        "M20 4l-9.5 9.5 M20 4h-3.5l-3 3 M20 4v3.5l-3 3 M9.5 17.5l-3 3 M6.5 14.5l-3 3",
    )

private val Person: ImageVector =
    parchmentStrokeIcon(
        "Person",
        "M15.5 8a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0z",
        "M5 20c.8-3.6 3.6-5.5 7-5.5s6.2 1.9 7 5.5",
    )

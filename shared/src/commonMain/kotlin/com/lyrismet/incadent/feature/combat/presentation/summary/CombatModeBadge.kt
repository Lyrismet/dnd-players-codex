package com.lyrismet.incadent.feature.combat.presentation.summary

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.IconBadge
import com.lyrismet.incadent.core.designsystem.component.icons.CombatTabIcon
import com.lyrismet.incadent.core.designsystem.component.icons.entity.AppEntityIcon
import com.lyrismet.incadent.core.designsystem.component.icons.entity.EntityIcons
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode

/** the kind of a fight in front of its journal row and its choice in "Какой бой?" - the fight glyph or the person */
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
            CombatMode.DETAILED -> CombatTabIcon(AppPalette.MaroonBright)
            CombatMode.SIMPLE -> AppEntityIcon(EntityIcons.Me, AppPalette.Azure, size = 18.dp)
        }
    }
}

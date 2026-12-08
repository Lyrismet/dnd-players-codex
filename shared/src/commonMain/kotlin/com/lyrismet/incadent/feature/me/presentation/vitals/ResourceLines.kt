package com.lyrismet.incadent.feature.me.presentation.vitals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppCells
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.CellSize
import com.lyrismet.incadent.core.designsystem.component.CellTone
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.feature.codex.domain.model.CharacterResource
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.me_resource_uses
import org.jetbrains.compose.resources.pluralStringResource

private const val PIPS_WEIGHT = 1.6f

/**
 * the counters of the character as lines of cells, a press spends or returns, a hold edits when [onHold] is set,
 * [separate] puts each in its own card with "1/1" beside the name (the simple fight)
 */
@Composable
fun ResourceLines(
    resources: List<CharacterResource>,
    onCellPress: (id: Long, index: Int) -> Unit,
    modifier: Modifier = Modifier,
    onHold: ((id: Long) -> Unit)? = null,
    separate: Boolean = false,
) {
    if (separate) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            resources.forEach { resource ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .appCard()
                        .padding(start = 14.dp, end = 8.dp)
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(resource.name, Modifier.weight(1f), style = AppText.rowTitle, color = AppPalette.TextPrimary)
                    Text(
                        "${resource.current}/${resource.max}",
                        style = AppText.footnote,
                        color = AppPalette.TextSecondary,
                    )
                    ResourceCells(resource, onPress = { onCellPress(resource.id, it) })
                }
            }
        }
        return
    }
    Column(modifier.fillMaxWidth().appCard().padding(start = 14.dp, end = 8.dp)) {
        resources.forEachIndexed { index, resource ->
            if (index > 0) AppDivider()
            ResourceLine(resource, { onCellPress(resource.id, it) }, onHold?.let { hold -> { hold(resource.id) } })
        }
    }
}

@Composable
private fun ResourceLine(
    resource: CharacterResource,
    onPress: (Int) -> Unit,
    onHold: (() -> Unit)?,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier
                .weight(1f)
                .then(if (onHold != null) Modifier.clickable(onClick = onHold) else Modifier)
                .padding(vertical = 8.dp),
        ) {
            Text(resource.name, style = MaterialTheme.typography.bodyLarge, color = AppPalette.TextPrimary)
            Text(
                pluralStringResource(Res.plurals.me_resource_uses, resource.max, resource.current, resource.max),
                style = AppText.caption,
                color = AppPalette.TextSecondary,
            )
        }
        ResourceCells(resource, onPress, Modifier.weight(PIPS_WEIGHT), onHold)
    }
}

@Composable
private fun ResourceCells(
    resource: CharacterResource,
    onPress: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onHold: (() -> Unit)? = null,
) = AppCells(
    total = resource.max,
    filled = resource.current,
    size = CellSize.Medium,
    tone = CellTone.Gold,
    // a press spends or returns the same way as on a spell level
    onPress = onPress,
    onHold = onHold,
    modifier = modifier,
)

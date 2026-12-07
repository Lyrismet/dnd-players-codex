package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes

/** a 34dp pressable chip in its own colours, with a grey ✕ after the text when [removable] */
@Composable
fun AppChip(
    text: String,
    color: Color,
    fill: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    removable: Boolean = false,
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
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = AppFontSize.BodyPlus),
            color = color,
            maxLines = 1,
        )
        if (removable) Text("✕", fontSize = AppFontSize.Small, color = AppPalette.TextSecondary)
    }
}

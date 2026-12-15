package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppSpacing
import com.lyrismet.incadent.core.designsystem.AppText

/**
 * a title with a description that may wrap under it, the block of a card, a banner, an option or a toggle. The gap
 * and the description line are the same everywhere, only the title's size changes with the place
 */
@Composable
fun AppTitleDescription(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = AppText.rowTitle,
    titleColor: Color = AppPalette.TextPrimary,
    descriptionColor: Color = AppPalette.TextSecondary,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.TitleDescription)) {
        Text(text = title, style = titleStyle, color = titleColor)
        if (!description.isNullOrBlank()) {
            Text(text = description, style = AppText.description, color = descriptionColor)
        }
    }
}

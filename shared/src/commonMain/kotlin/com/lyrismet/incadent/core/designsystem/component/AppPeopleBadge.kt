package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.interFontFamily

/** two people side by side, the mark of something shared with others */
val PeopleIcon: ImageVector =
    parchmentStrokeIcon(
        "People",
        "M13 7a4 4 0 1 1-8 0a4 4 0 1 1 8 0z",
        "M2 21v-1a5 5 0 0 1 5-5h4a5 5 0 0 1 5 5v1",
        "M16 3.2a4 4 0 0 1 0 7.6",
        "M22 21v-1a5 5 0 0 0-3.5-4.8",
    )

/** a 24dp tinted pill with the people mark and a count - the members of a room on its campaign card */
@Composable
fun AppPeopleBadge(
    count: Int,
    description: String,
    modifier: Modifier = Modifier,
    color: Color = AppPalette.Azure,
) {
    Row(
        modifier =
            modifier
                .height(24.dp)
                .clip(AppShapes.Badge)
                .background(color.copy(alpha = 0.12f))
                .padding(horizontal = 7.dp)
                .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(PeopleIcon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(
            text = count.toString(),
            style = TextStyle(fontFamily = interFontFamily(), fontWeight = FontWeight.Bold, fontSize = 12.sp),
            color = color,
        )
    }
}

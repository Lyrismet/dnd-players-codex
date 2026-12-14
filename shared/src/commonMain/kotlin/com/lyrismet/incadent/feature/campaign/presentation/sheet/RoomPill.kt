package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.component.PeopleIcon
import com.lyrismet.incadent.core.designsystem.component.appCard
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.room_members_description
import org.jetbrains.compose.resources.stringResource

/** the mark of a shared campaign next to its name, it opens the room sheet */
@Composable
fun RoomPill(
    members: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.room_members_description, members)
    Row(
        modifier =
            modifier
                .height(34.dp)
                .appCard(AppShapes.Control, AppPalette.Surface, AppPalette.Border, onClick = onClick)
                .padding(horizontal = 10.dp)
                .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(PeopleIcon, contentDescription = null, tint = AppPalette.Azure, modifier = Modifier.size(16.dp))
        // no number until the server or its cache has said one
        if (members > 0) {
            Text(members.toString(), color = AppPalette.TextDescription, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** the campaign switcher of a screen header with the room mark after it for a shared campaign */
@Composable
fun CampaignHeaderPills(
    name: String,
    contentDescription: String,
    roomMembers: Int?,
    onEvent: (CampaignSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CampaignSwitcherPill(
            text = name,
            contentDescription = contentDescription,
            onClick = { onEvent(CampaignSheetEvent.LibraryOpened) },
            modifier = Modifier.weight(1f, fill = false),
            muted = muted,
        )
        if (roomMembers != null) RoomPill(roomMembers, { onEvent(CampaignSheetEvent.RoomClicked) })
    }
}

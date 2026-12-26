package com.lyrismet.incadent.feature.session.presentation.text

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.centeredLine
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.HeaderDivider
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.format.joinWithDot
import com.lyrismet.incadent.core.share.FittingRows
import com.lyrismet.incadent.core.share.PictureFrame
import com.lyrismet.incadent.core.share.PictureMoreRow
import com.lyrismet.incadent.core.share.PictureNote
import com.lyrismet.incadent.core.share.PicturePreviewSize
import com.lyrismet.incadent.core.share.PictureTitle
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatCardItem
import com.lyrismet.incadent.feature.combat.presentation.summary.OutcomeBadge
import com.lyrismet.incadent.feature.mention.presentation.MentionChip
import com.lyrismet.incadent.feature.mention.presentation.MentionChipItem
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_list_rounds
import incadent.shared.generated.resources.share_image_fight_top
import incadent.shared.generated.resources.share_image_fights
import incadent.shared.generated.resources.share_image_mentions
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** what the picture of a session shows, [overline] is its number and campaign, [dates] its days and count of notes */
@Immutable
data class SessionPicture(
    val overline: String,
    val title: String,
    val dates: String,
    val mentions: List<MentionChipItem>,
    val fights: List<CombatCardItem>,
)

/** the results of a session as a picture for a chat, the text of its notes is never on it */
@Composable
fun SessionPictureFrame(
    picture: SessionPicture,
    layer: GraphicsLayer,
    modifier: Modifier = Modifier,
    maxSize: DpSize = PicturePreviewSize,
) {
    PictureFrame(layer, maxSize, modifier) {
        SectionOverline(picture.overline, fontSize = AppFontSize.Tiny, letterSpacing = 0.16.em)
        PictureTitle(picture.title, AppFontSize.SheetTitle)
        PictureNote(picture.dates, Modifier.offset(y = (-6).dp))
        HeaderDivider()
        if (picture.mentions.isNotEmpty()) {
            BlockTitle(stringResource(Res.string.share_image_mentions))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                picture.mentions.forEach {
                    MentionChip(it, onClick = null, fontSize = AppFontSize.Caption, glyphSize = 11.dp)
                }
            }
        }
        if (picture.fights.isNotEmpty()) {
            BlockTitle(stringResource(Res.string.share_image_fights, picture.fights.size))
            FittingRows(
                count = picture.fights.size,
                more = { PictureMoreRow(it) },
                modifier = Modifier.weight(1f, fill = false),
            ) { index -> FightRow(picture.fights[index]) }
        }
    }
}

@Composable
private fun BlockTitle(text: String) {
    SectionOverline(text, color = AppPalette.TextTertiary, fontSize = 9.5.sp, letterSpacing = 0.16.em)
}

@Composable
private fun FightRow(fight: CombatCardItem) {
    Column {
        AppDivider()
        Row(
            modifier = Modifier.padding(vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = fight.title,
                    style = AppText.rowTitle.copy(fontSize = AppFontSize.BodyPlus).centeredLine(),
                    color = AppPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PictureNote(
                    joinWithDot(
                        pluralStringResource(Res.plurals.combat_list_rounds, fight.rounds, fight.rounds),
                        fight.summary.highlights.topDamage
                            ?.let { (name, amount) -> stringResource(Res.string.share_image_fight_top, name, amount) }
                            .orEmpty(),
                    ),
                )
            }
            OutcomeBadge(fight.outcome)
        }
    }
}

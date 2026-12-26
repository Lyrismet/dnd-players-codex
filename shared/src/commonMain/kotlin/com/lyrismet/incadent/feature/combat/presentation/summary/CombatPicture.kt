package com.lyrismet.incadent.feature.combat.presentation.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.centeredLine
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.Dot
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.designsystem.component.appCard
import com.lyrismet.incadent.core.share.FittingRows
import com.lyrismet.incadent.core.share.PictureFrame
import com.lyrismet.incadent.core.share.PictureMoreRow
import com.lyrismet.incadent.core.share.PictureNote
import com.lyrismet.incadent.core.share.PicturePreviewSize
import com.lyrismet.incadent.core.share.PictureTitle
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.results.ShareRow
import com.lyrismet.incadent.feature.combat.domain.results.ShareTable
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_results_col_dealt
import incadent.shared.generated.resources.combat_results_col_member
import incadent.shared.generated.resources.combat_results_top
import incadent.shared.generated.resources.share_image_col_healed
import incadent.shared.generated.resources.share_image_col_taken
import incadent.shared.generated.resources.share_image_fight_overline
import org.jetbrains.compose.resources.stringResource

/** what the picture of a fight shows, [place] is its campaign, session and date */
@Immutable
data class CombatPicture(
    val card: CombatCardItem,
    val place: String,
    val table: ShareTable,
)

/** the sizes of the table, a big fight takes the tight ones */
private class TableLook(
    val column: Dp,
    val rowPadding: Dp,
    val name: TextUnit,
    val number: TextUnit,
)

private val FullLook = TableLook(44.dp, 7.dp, AppFontSize.Medium, AppFontSize.Large)

// a fight that keeps its columns but has no room for full rows
private val TightLook = TableLook(44.dp, 4.dp, AppFontSize.SmallPlus, AppFontSize.BodyPlus)
private val CompactLook = TableLook(42.dp, 4.dp, AppFontSize.SmallPlus, AppFontSize.BodyPlus)

/** the results of a fight as a picture for a chat */
@Composable
fun CombatPictureFrame(
    picture: CombatPicture,
    layer: GraphicsLayer,
    modifier: Modifier = Modifier,
    maxSize: DpSize = PicturePreviewSize,
) {
    PictureFrame(layer, maxSize, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionOverline(
                text = stringResource(Res.string.share_image_fight_overline, fightMeta(picture.card)),
                color = AppPalette.MaroonBright,
                fontSize = AppFontSize.Tiny,
                letterSpacing = 0.16.em,
                modifier = Modifier.weight(1f),
            )
            OutcomeBadge(picture.card.outcome)
        }
        PictureTitle(
            picture.card.title,
            if (picture.table.compact) AppFontSize.HeadingPlus else AppFontSize.SubDisplay,
        )
        PictureNote(picture.place, Modifier.offset(y = (-6).dp))
        PictureTable(picture.table, Modifier.weight(1f, fill = false))
        picture.card.summary.highlights.topDamage?.let { (name, amount) ->
            Text(
                text = stringResource(Res.string.combat_results_top, name, amount),
                style = AppText.rowNote.copy(fontSize = AppFontSize.CaptionPlus).centeredLine(),
                color = AppPalette.TextDescription,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .appCard(AppShapes.Small, AppPalette.SurfaceInput, border = null)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun PictureTable(
    table: ShareTable,
    modifier: Modifier = Modifier,
) {
    val look = if (table.compact) CompactLook else FullLook
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .appCard(AppShapes.Field, AppPalette.Background.copy(alpha = 0.7f), AppPalette.BorderSubtle)
                .padding(start = 11.dp, top = 9.dp, end = 11.dp, bottom = 3.dp),
    ) {
        Row(Modifier.padding(bottom = 5.dp)) {
            ColumnTitle(stringResource(Res.string.combat_results_col_member), TextAlign.Start, Modifier.weight(1f))
            listOf(
                Res.string.combat_results_col_dealt,
                Res.string.share_image_col_taken,
                Res.string.share_image_col_healed,
            ).forEach { ColumnTitle(stringResource(it), TextAlign.End, Modifier.width(look.column)) }
        }
        val tightRow: @Composable (Int) -> Unit = { index ->
            Column {
                AppDivider()
                TableRow(table.rows[index].copy(subtitle = ""), TightLook)
            }
        }
        FittingRows(
            count = table.rows.size,
            more = { PictureMoreRow(it) },
            modifier = Modifier.weight(1f, fill = false),
            tightRow = if (table.compact) null else tightRow,
        ) { index ->
            Column {
                AppDivider()
                TableRow(table.rows[index], look)
            }
        }
    }
}

@Composable
private fun ColumnTitle(
    text: String,
    align: TextAlign,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = AppText.fieldOverline.copy(fontSize = 8.5.sp, letterSpacing = 0.06.em).centeredLine(),
        color = AppPalette.TextTertiary,
        textAlign = align,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun TableRow(
    row: ShareRow,
    look: TableLook,
) {
    Row(Modifier.padding(vertical = look.rowPadding), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(size = 6.dp, color = row.side.pictureColor())
                Text(
                    text = row.name,
                    style = AppText.rowTitle.copy(fontSize = look.name).centeredLine(),
                    color = AppPalette.TextPrimary,
                    textDecoration = TextDecoration.LineThrough.takeIf { row.defeated },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.subtitle.isNotEmpty()) {
                Text(
                    text = row.subtitle,
                    style = AppText.rowNote.copy(fontSize = AppFontSize.CaptionPlus).centeredLine(),
                    color = AppPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 13.dp),
                )
            }
        }
        val number = AppText.rowTitle.copy(fontSize = look.number, fontWeight = FontWeight.Bold).centeredLine()
        TableNumber(row.dealt, AppPalette.TextHeading, number, Modifier.width(look.column))
        TableNumber(row.taken, AppPalette.MaroonBright, number, Modifier.width(look.column))
        TableNumber(row.healed, AppPalette.EmeraldBright, number, Modifier.width(look.column))
    }
}

// a zero says nothing happened, so it steps back
@Composable
private fun TableNumber(
    value: Int,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        text = value.toString(),
        style = style,
        color = if (value == 0) AppPalette.TextTertiary else color,
        textAlign = TextAlign.End,
        modifier = modifier,
    )
}

// the party is blue here as its chips are, gold is left to the sign of the app
private fun CombatSide.pictureColor(): Color = if (this == CombatSide.PARTY) AppPalette.Azure else dotColor()

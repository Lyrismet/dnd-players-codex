package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import com.lyrismet.incadent.core.designsystem.component.parchmentStrokeIcon
import com.lyrismet.incadent.feature.campaign.domain.model.SyncStatus
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.sync_broken_title
import incadent.shared.generated.resources.sync_failed_title
import incadent.shared.generated.resources.sync_offline_title
import incadent.shared.generated.resources.sync_pending_title
import incadent.shared.generated.resources.sync_synced_title
import incadent.shared.generated.resources.sync_syncing_title
import incadent.shared.generated.resources.sync_unavailable_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SPIN_MILLIS = 900
private const val ARC_DEGREES = 90f
private const val TOP_DEGREES = -90f
private const val FULL_TURN = 360f
private const val TRACK_ALPHA = 0.25f

private val CloudOffIcon =
    parchmentStrokeIcon("CloudOff", "M7 18h10a4 4 0 0 0 .7-7.9A6 6 0 0 0 6.2 9.3 4.4 4.4 0 0 0 7 18z", "M3 3l18 18")

/** the short name of a status - the title of its line in the room sheet and what a screen reader hears */
@Composable
fun syncTitle(status: SyncStatus): String =
    when (status) {
        SyncStatus.Synced -> stringResource(Res.string.sync_synced_title)
        SyncStatus.Syncing -> stringResource(Res.string.sync_syncing_title)
        SyncStatus.Offline -> stringResource(Res.string.sync_offline_title)
        is SyncStatus.Pending -> pluralStringResource(Res.plurals.sync_pending_title, status.count, status.count)
        is SyncStatus.Failed ->
            stringResource(if (status.refused) Res.string.sync_failed_title else Res.string.sync_broken_title)
        SyncStatus.Unavailable -> stringResource(Res.string.sync_unavailable_title)
    }

/** the colour of a status that wants attention, null while there is nothing to worry about */
val SyncStatus.alarmColor: Color?
    get() =
        when (this) {
            is SyncStatus.Pending -> AppPalette.Wound
            is SyncStatus.Failed, SyncStatus.Unavailable -> AppPalette.MaroonBright
            SyncStatus.Synced, SyncStatus.Syncing, SyncStatus.Offline -> null
        }

/** the sign of a status, told apart by its shape and not by colour alone */
@Composable
fun SyncSign(
    status: SyncStatus,
    modifier: Modifier = Modifier,
) {
    when (status) {
        SyncStatus.Synced -> Box(modifier.size(8.dp).background(AppPalette.EmeraldBright, CircleShape))
        SyncStatus.Syncing -> SpinningArc(modifier)
        SyncStatus.Offline ->
            Icon(CloudOffIcon, null, modifier.size(16.dp), tint = AppPalette.TextSecondary)
        is SyncStatus.Pending ->
            Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("↑", color = AppPalette.Wound, style = signStyle())
                Text(status.count.toString(), color = AppPalette.Wound, style = signStyle())
            }
        is SyncStatus.Failed, SyncStatus.Unavailable ->
            Box(modifier.size(16.dp).background(AppPalette.MaroonBright, CircleShape), Alignment.Center) {
                Text("!", color = AppPalette.Background, style = signStyle())
            }
    }
}

@Composable
@ReadOnlyComposable
private fun signStyle() = MaterialTheme.typography.labelLarge.copy(fontSize = AppFontSize.Small, lineHeight = 14.sp)

@Composable
private fun SpinningArc(modifier: Modifier = Modifier) {
    // a still arc when less motion is asked for, and no running animation behind it
    val turn =
        if (LocalReduceMotion.current) {
            null
        } else {
            rememberInfiniteTransition(label = "sync").animateFloat(
                initialValue = 0f,
                targetValue = FULL_TURN,
                animationSpec = infiniteRepeatable(tween(SPIN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
                label = "turn",
            )
        }
    val color = AppPalette.Gold
    Canvas(modifier.size(14.dp)) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arc = Size(size.width - stroke.width, size.height - stroke.width)
        drawArc(color.copy(alpha = TRACK_ALPHA), 0f, FULL_TURN, false, Offset(inset, inset), arc, style = stroke)
        val start = TOP_DEGREES + (turn?.value ?: 0f)
        drawArc(color, start, ARC_DEGREES, false, Offset(inset, inset), arc, style = stroke)
    }
}

package com.lyrismet.incadent.core.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.lyrismet.incadent.core.designsystem.AppFontSize
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.AppDivider
import com.lyrismet.incadent.core.designsystem.component.DiamondOutline
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.share_image_more
import incadent.shared.generated.resources.splash_app_name
import org.jetbrains.compose.resources.stringResource
import kotlin.math.min
import kotlin.math.roundToInt

// 4 by 5 that grows with its content up to 9 by 16
private const val WIDTH_PX = 1080
private const val MIN_HEIGHT_PX = 1350
private const val MAX_HEIGHT_PX = 1920

// the width the design draws the picture at
private const val WIDTH_DP = 320f
private const val GLOW_END = 0.8f
private const val TITLE_MAX_LINES = 3

/** the room a sheet gives to the preview of a picture */
val PicturePreviewSize = DpSize(250.dp, 340.dp)

/** a picture with the app's sign, laid out at its own 1080 px, kept in [layer] and shown scaled down into [maxSize] */
@Composable
fun PictureFrame(
    layer: GraphicsLayer,
    maxSize: DpSize,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.clip(AppShapes.Badge).border(1.dp, AppPalette.Border, AppShapes.Badge)) {
        Box(
            propagateMinConstraints = true,
            modifier =
                Modifier
                    .layout { measurable, _ ->
                        val picture =
                            measurable.measure(Constraints(WIDTH_PX, WIDTH_PX, MIN_HEIGHT_PX, MAX_HEIGHT_PX))
                        val scale = min(maxSize.width.toPx() / picture.width, maxSize.height.toPx() / picture.height)
                        layout((picture.width * scale).roundToInt(), (picture.height * scale).roundToInt()) {
                            picture.placeWithLayer(0, 0) {
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                        }
                    }.drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    },
        ) {
            CompositionLocalProvider(LocalDensity provides Density(WIDTH_PX / WIDTH_DP, fontScale = 1f)) {
                Column(
                    modifier = Modifier.pictureBackground().padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content,
                    )
                    AppSign(Modifier.padding(top = 26.dp))
                }
            }
        }
    }
}

/** the serif title of a shared picture, three lines at most */
@Composable
fun PictureTitle(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium.copy(fontSize = fontSize, lineHeight = 1.15.em),
        color = AppPalette.TextHeading,
        maxLines = TITLE_MAX_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** the grey line of a shared picture, under its title or a row */
@Composable
fun PictureNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = AppText.description.copy(fontSize = AppFontSize.CaptionPlus),
        color = AppPalette.TextSecondary,
        modifier = modifier,
    )
}

/** "и ещё 4" in place of the rows a shared picture has no room for */
@Composable
fun PictureMoreRow(
    hidden: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        AppDivider()
        PictureNote(stringResource(Res.string.share_image_more, hidden), Modifier.padding(vertical = 5.dp))
    }
}

private fun Modifier.pictureBackground(): Modifier =
    background(AppPalette.Background).drawBehind {
        drawRect(
            Brush.radialGradient(
                0f to AppPalette.SurfaceInput,
                GLOW_END to AppPalette.Background,
                center = Offset(size.width / 2, 0f),
                radius = size.width,
            ),
        )
    }

@Composable
private fun AppSign(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppDivider(Modifier.width(22.dp), AppPalette.Gold)
        DiamondOutline(size = 6.dp)
        Text(
            text = stringResource(Res.string.splash_app_name),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = AppFontSize.Large, letterSpacing = 0.04.em),
            color = AppPalette.GoldBright,
        )
        AppDivider(Modifier.weight(1f), AppPalette.Border)
    }
}

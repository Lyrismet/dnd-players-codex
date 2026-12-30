package com.lyrismet.incadent.core.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppText
import com.lyrismet.incadent.core.designsystem.component.FormPrimaryButton
import com.lyrismet.incadent.core.designsystem.component.OverlineStyle
import com.lyrismet.incadent.core.designsystem.component.SectionOverline
import com.lyrismet.incadent.core.errors.AppErrors
import com.lyrismet.incadent.core.file.rememberPictureSharing
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.session_text_preview
import incadent.shared.generated.resources.session_text_send
import incadent.shared.generated.resources.share_image_failed
import org.jetbrains.compose.resources.stringResource
import kotlin.coroutines.cancellation.CancellationException

/** the preview of a [picture] and its button, while [sending] is set it is saved and shared, then [onDone] is called */
@Composable
fun PictureShare(
    sending: Boolean,
    onSend: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable (GraphicsLayer, Modifier) -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val share = rememberPictureSharing()
    val currentOnDone by rememberUpdatedState(onDone)
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(sending) {
        if (!sending) return@LaunchedEffect
        val result = runCatching { share(layer.toImageBitmap()) }
        result.exceptionOrNull()?.let {
            if (it is CancellationException) throw it
            AppErrors.report("Share", "the picture was not shared", it)
        }
        failed = result.isFailure
        currentOnDone()
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionOverline(stringResource(Res.string.session_text_preview), style = OverlineStyle.Page)
        picture(layer, Modifier.align(Alignment.CenterHorizontally))
        if (failed) {
            Text(
                text = stringResource(Res.string.share_image_failed),
                style = AppText.description,
                color = AppPalette.MaroonBright,
            )
        }
        FormPrimaryButton(text = stringResource(Res.string.session_text_send), onClick = onSend, enabled = !sending)
    }
}

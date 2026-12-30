package com.lyrismet.incadent.core.file

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** writes a picture as a png and hands it to the system share sheet */
@Composable
expect fun rememberPictureSharing(): suspend (ImageBitmap) -> Unit

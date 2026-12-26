package com.lyrismet.incadent.core.file

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PNG_MIME = "image/png"
private const val PNG_EXTENSION = "png"
private const val PNG_QUALITY = 100

@Composable
@ReadOnlyComposable
actual fun rememberPictureSharing(): suspend (ImageBitmap) -> Unit {
    val context = LocalContext.current
    return { picture ->
        val name = withContext(Dispatchers.IO) { context.writePicture(picture) }
        context.shareExport(name, PNG_MIME)
    }
}

// a new name each time, other apps remember a picture by its uri and would show the one shared before
private fun Context.writePicture(picture: ImageBitmap): String {
    val file = exportFile("incadent-${System.currentTimeMillis()}.$PNG_EXTENSION")
    file.parentFile?.listFiles { old -> old.extension == PNG_EXTENSION }?.forEach { it.delete() }
    val written =
        file.outputStream().use {
            picture.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)
        }
    check(written) { "the picture cannot be written" }
    return file.name
}

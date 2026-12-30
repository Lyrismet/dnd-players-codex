package com.lyrismet.incadent.core.file

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.interop.LocalUIViewController
import com.lyrismet.incadent.core.portrait.toNSData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberPictureSharing(): suspend (ImageBitmap) -> Unit {
    val root = LocalUIViewController.current
    return { picture ->
        val path = withContext(Dispatchers.IO) { writePicture(picture) }
        val share =
            UIActivityViewController(
                activityItems = listOf(NSURL.fileURLWithPath(path)),
                applicationActivities = null,
            )
        share.popoverPresentationController?.sourceView = root.view
        root.presentViewController(share, animated = true, completion = null)
    }
}

private fun writePicture(picture: ImageBitmap): String {
    val png = Image.makeFromBitmap(picture.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)
    // a name of its own, the picture shared before may still be on its way
    val path = "${NSTemporaryDirectory()}incadent-${NSUUID().UUIDString}.png"
    check(png != null && png.bytes.toNSData().writeToFile(path, atomically = true)) { "the picture cannot be written" }
    return path
}

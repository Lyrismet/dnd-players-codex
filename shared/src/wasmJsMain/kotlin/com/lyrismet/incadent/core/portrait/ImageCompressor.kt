package com.lyrismet.incadent.core.portrait

// shortcut: photos are out of the spike, they pass through unchanged
actual class ImageCompressor {
    actual fun compressToJpeg(
        bytes: ByteArray,
        maxDimensionPx: Int,
        targetBytes: Int,
    ): ByteArray = bytes

    actual fun cropToJpeg(
        bytes: ByteArray,
        crop: CropRect,
        outWidth: Int,
        outHeight: Int,
        targetBytes: Int,
    ): ByteArray = bytes
}

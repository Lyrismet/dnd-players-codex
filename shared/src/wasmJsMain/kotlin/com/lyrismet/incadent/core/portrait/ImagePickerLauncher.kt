package com.lyrismet.incadent.core.portrait

import androidx.compose.runtime.Composable

@Composable
actual fun rememberImagePickerLauncher(onPick: (ByteArray) -> Unit): ImagePickerLauncher =
    ImagePickerLauncher(launchCamera = {}, launchGallery = {})

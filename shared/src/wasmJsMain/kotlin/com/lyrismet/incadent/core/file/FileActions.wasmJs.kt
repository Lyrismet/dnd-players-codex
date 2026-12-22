package com.lyrismet.incadent.core.file

import androidx.compose.runtime.Composable

@Composable
actual fun rememberFilePicker(onPick: (FileOrigin) -> Unit): () -> Unit = {}

@Composable
actual fun rememberFileSharing(): (String) -> Unit = {}

@Composable
actual fun rememberFileSaver(
    onFolder: (SaveFolder) -> Unit,
    onSave: (Boolean) -> Unit,
): FileSaver = FileSaver(hasDefaultFolder = false, pickFolder = {}, save = { _, _, _ -> onSave(false) })

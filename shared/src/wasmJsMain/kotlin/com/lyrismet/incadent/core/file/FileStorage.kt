package com.lyrismet.incadent.core.file

// shortcut: files are out of the spike, a browser would hand them over as a Blob download
actual class FileStorage {
    actual fun createSink(fileName: String): FileSink = MemoryFile()

    actual fun sizeOf(fileName: String): Long = 0L
}

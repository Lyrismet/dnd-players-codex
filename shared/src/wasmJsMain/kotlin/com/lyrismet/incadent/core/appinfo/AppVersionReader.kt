package com.lyrismet.incadent.core.appinfo

actual class AppVersionReader {
    actual fun read(): AppVersion = AppVersion.of(null, null)
}

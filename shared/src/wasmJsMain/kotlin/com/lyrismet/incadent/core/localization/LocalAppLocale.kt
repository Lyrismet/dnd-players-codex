package com.lyrismet.incadent.core.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.lyrismet.incadent.core.preferences.deviceLanguageTag

// shortcut: string resources follow the browser language, an override needs a navigator.languages patch in index.html
actual object LocalAppLocale {
    private val LocalLocaleTag = staticCompositionLocalOf { deviceLanguageTag() }

    actual val current: String
        @Composable get() = LocalLocaleTag.current

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> = LocalLocaleTag.provides(value ?: deviceLanguageTag())
}

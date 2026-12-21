package com.lyrismet.incadent.core.preferences

import kotlinx.browser.window

actual fun deviceLanguageTag(): String = window.navigator.language.substringBefore('-')

package com.lyrismet.incadent.core.preferences

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.StorageSettings
import com.russhwolf.settings.observable.makeObservable

@OptIn(ExperimentalSettingsApi::class)
actual class SettingsFactory {
    actual fun createSettings(): ObservableSettings = StorageSettings().makeObservable()
}

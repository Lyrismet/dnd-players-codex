package com.lyrismet.incadent.core.preferences

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getBooleanFlow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

// the android backup agent reads and writes the same two keys
internal const val KEY_CLOUD_COPY_OVER_LIMIT = "cloud_copy_over_limit"
internal const val KEY_CLOUD_COPY_WITHOUT_PHOTOS = "cloud_copy_without_photos"

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class CloudCopyRepositoryImpl(
    private val settings: ObservableSettings,
) : CloudCopyRepository {
    @OptIn(ExperimentalSettingsApi::class)
    override fun observe(): Flow<CloudCopy> =
        combine(
            settings.getBooleanFlow(KEY_CLOUD_COPY_OVER_LIMIT, false),
            settings.getBooleanFlow(KEY_CLOUD_COPY_WITHOUT_PHOTOS, false),
            ::CloudCopy,
        )

    override fun setWithoutPhotos(withoutPhotos: Boolean) {
        settings.putBoolean(KEY_CLOUD_COPY_WITHOUT_PHOTOS, withoutPhotos)
        // the switch shows only after the limit was hit, so photos put back are over it again until the next copy
        settings.putBoolean(KEY_CLOUD_COPY_OVER_LIMIT, !withoutPhotos)
    }
}

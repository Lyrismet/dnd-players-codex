package com.lyrismet.incadent.core.preferences

import kotlinx.coroutines.flow.Flow

/** the state of the system cloud copy of this device, [overLimit] stops it from being refreshed */
data class CloudCopy(
    val overLimit: Boolean = false,
    val withoutPhotos: Boolean = false,
)

interface CloudCopyRepository {
    fun observe(): Flow<CloudCopy>

    fun setWithoutPhotos(withoutPhotos: Boolean)
}

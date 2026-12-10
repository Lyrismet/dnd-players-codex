package com.lyrismet.incadent.feature.campaign.domain.repository

import kotlinx.coroutines.flow.Flow

/** what the signed-in account is allowed to do, granted outside the app */
interface EntitlementRepository {
    /** the `sync` right - creating rooms and personal sync, joining by code needs no right */
    fun observeCanCreateRooms(): Flow<Boolean>
}

package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import dev.zacsweers.metro.Inject

/** what the campaign sheets need for rooms, one parameter for every screen that shows them */
@Inject
class RoomServices(
    val auth: AuthRepository,
    val entitlements: EntitlementRepository,
    val rooms: RoomRepository,
    val sync: SyncRepository,
)

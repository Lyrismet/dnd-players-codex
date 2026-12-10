package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository

/** the platform's way to the Firebase services, built by the entry point and handed to the graph */
expect class RemoteFactory {
    fun auth(): AuthRepository

    fun entitlements(): RemoteEntitlementSource

    fun records(): RemoteRecordStore

    fun rooms(): RemoteRoomSource
}

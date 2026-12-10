package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository

// shortcut: iOS has no Firebase yet so the shared rows stay hidden, add the native SDK before the App Store
actual class RemoteFactory {
    actual fun auth(): AuthRepository = UnavailableAuthRepository

    actual fun entitlements(): RemoteEntitlementSource = UnavailableEntitlementSource

    actual fun records(): RemoteRecordStore = UnavailableRecordStore

    actual fun rooms(): RemoteRoomSource = UnavailableRoomSource
}

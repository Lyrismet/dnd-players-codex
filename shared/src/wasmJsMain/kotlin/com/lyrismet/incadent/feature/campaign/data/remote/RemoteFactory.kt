package com.lyrismet.incadent.feature.campaign.data.remote

import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository

// shortcut: no Firebase in the spike, GitLive or the JS SDK would come in here
actual class RemoteFactory {
    actual fun auth(): AuthRepository = UnavailableAuthRepository

    actual fun entitlements(): RemoteEntitlementSource = UnavailableEntitlementSource

    actual fun records(): RemoteRecordStore = UnavailableRecordStore

    actual fun rooms(): RemoteRoomSource = UnavailableRoomSource
}

package com.lyrismet.incadent.feature.campaign.data.remote

import kotlinx.coroutines.flow.Flow

/** the product flags set to true for one account, `sync` and later `pro` */
interface RemoteEntitlementSource {
    fun observeFlags(uid: String): Flow<Set<String>>
}

const val SYNC_FLAG = "sync"

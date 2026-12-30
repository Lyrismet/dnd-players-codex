package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.core.file.FileSource
import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.model.Coin
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence

// a bare jpeg header that reads as 16 by 32 pixels
internal val TINY_JPEG =
    byteArrayOf(-1, -40, -1, -64, 0, 17, 8, 0, 32, 0, 16, 3, 1, 34, 0, 2, 17, 1, 3, 17, 1, -1, -39)

/** a file written to memory as the origin an import reads from, every open starts at its first line */
internal fun origin(file: MemoryFile): FileOrigin =
    object : FileOrigin {
        override val name = "test.incadent.json"

        override fun open(): FileSource = MemoryFile(file.text.lines())
    }

/** a party record of level 7 with 31 of 40 hit points, [mine] marks it as the player's own */
internal fun AppDatabase.addMember(
    campaignId: String,
    name: String,
    mine: Boolean,
): Long {
    partyMemberQueries.insert(
        name,
        "Bard",
        "",
        "",
        7,
        "",
        mine,
        PartyPresence.IN,
        40,
        31,
        "",
        null,
        null,
        campaignId,
        "$campaignId-$name",
        "",
        null,
        "",
    )
    return partyMemberQueries.lastInsertRowId().executeAsOne()
}

/** a worn thing the party record [owner] carries */
internal fun AppDatabase.addItem(
    campaignId: String,
    name: String,
    owner: Long,
): Long {
    itemQueries.insert(
        name,
        2,
        5,
        Coin.GOLD,
        EntityKind.PARTY,
        owner,
        "",
        null,
        null,
        campaignId,
        "$campaignId-$name",
        true,
        null,
    )
    return itemQueries.lastInsertRowId().executeAsOne()
}

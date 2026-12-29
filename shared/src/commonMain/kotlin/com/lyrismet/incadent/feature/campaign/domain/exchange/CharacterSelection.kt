package com.lyrismet.incadent.feature.campaign.domain.exchange

import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeGraph
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeKind
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeRef
import com.lyrismet.incadent.feature.campaign.domain.model.ExportMode
import com.lyrismet.incadent.feature.campaign.domain.model.RecordSelection

/** the file of one character - the party record [memberId] with its sheet and the things it carries */
fun characterSelection(
    memberId: Long,
    graph: ExchangeGraph,
): RecordSelection {
    val hero = ExchangeRef(ExchangeKind.PARTY, memberId)
    return RecordSelection(
        party = setOf(memberId),
        items = graph.itemOwner.filterValues { it == hero }.keys,
        liveFight = false,
        mode = ExportMode.SELF,
        characterId = memberId,
    )
}

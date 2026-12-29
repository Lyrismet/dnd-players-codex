package com.lyrismet.incadent.feature.campaign.domain.exchange

import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeGraph
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeKind
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeRef
import com.lyrismet.incadent.feature.campaign.domain.model.ExportMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class CharacterSelectionTest {
    @Test
    fun `a character file takes the hero and only what the hero carries`() {
        val graph =
            ExchangeGraph(
                itemOwner =
                    mapOf(
                        1L to ExchangeRef(ExchangeKind.PARTY, 7),
                        2L to ExchangeRef(ExchangeKind.PARTY, 8),
                        3L to ExchangeRef(ExchangeKind.NPC, 7),
                        4L to null,
                    ),
            )
        val selection = characterSelection(7, graph)
        assertEquals(setOf(7L), selection.party)
        assertEquals(setOf(1L), selection.items)
        assertEquals(ExportMode.SELF, selection.mode)
        assertEquals(7L, selection.characterId)
        assertFalse(selection.liveFight)
        assertEquals(emptySet(), selection.sessions)
    }
}

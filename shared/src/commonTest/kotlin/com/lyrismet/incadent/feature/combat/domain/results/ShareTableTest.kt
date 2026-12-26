package com.lyrismet.incadent.feature.combat.domain.results

import com.lyrismet.incadent.feature.combat.domain.model.CombatEventKind
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShareTableTest {
    private val hero = member(1, "Мира", CombatSide.PARTY)
    private val healer = member(2, "Торвальд", CombatSide.PARTY)
    private val captain = member(3, "Капитан Скарр", CombatSide.ENEMY)
    private val pirates =
        listOf("I", "II", "III", "IV", "V", "VI").mapIndexed { index, number ->
            member(10L + index, "Пират $number", CombatSide.ENEMY, state = CombatState.DOWN)
        }

    private val heal = marker(1, CombatEventKind.HEAL, 2, 1).copy(amount = 12)

    @Test
    fun `eight participants keep a row and a subtitle each`() {
        val table = shareTable(combatOf(listOf(hero, healer) + pirates, listOf(heal))) { "class of ${it.name}" }

        assertFalse(table.compact)
        assertEquals(8, table.rows.size)
        assertEquals("class of Мира", table.rows.first().subtitle)
        assertEquals(listOf(0, 12), table.rows.take(2).map { it.healed })
    }

    @Test
    fun `more than eight fold the same enemies and drop the subtitles`() {
        val events = listOf(strike(1, 1, 10, 9), strike(2, 1, 11, 7), strike(3, 12, 2, 4))
        val table = shareTable(combatOf(listOf(hero, healer, captain) + pirates, events)) { "class" }

        assertTrue(table.compact)
        assertEquals(listOf("Мира", "Торвальд", "Капитан Скарр", "Пират ×6"), table.rows.map { it.name })
        assertTrue(table.rows.all { it.subtitle.isEmpty() })
        val folded = table.rows.last()
        assertEquals(4 to 16, folded.dealt to folded.taken)
        assertTrue(folded.defeated)
        assertFalse(table.rows[2].defeated)
    }

    @Test
    fun `a folded row is struck out only when all of them are down`() {
        val standing = pirates.first().copy(state = CombatState.WHOLE)
        val table = shareTable(combatOf(listOf(hero, healer, captain, standing) + pirates.drop(1))) { "" }

        assertFalse(table.rows.last().defeated)
    }

    @Test
    fun `a fallen party member is not struck out and party namesakes are not folded`() {
        val party =
            List(9) { member(20L + it, "Страж ${"I".repeat(it % 3 + 1)}", CombatSide.PARTY, state = CombatState.DOWN) }
        val table = shareTable(combatOf(party)) { "" }

        assertEquals(9, table.rows.size)
        assertTrue(table.rows.none { it.defeated })
    }
}

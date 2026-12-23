package com.lyrismet.incadent.feature.combat.presentation.simple

import com.lyrismet.incadent.feature.combat.presentation.round.CombatRoundEvent
import com.lyrismet.incadent.feature.me.domain.HitPointMode
import kotlin.test.Test
import kotlin.test.assertEquals

class HpDraftTest {
    private fun HpDraft.keys(vararg events: CombatRoundEvent): HpDraft =
        events.fold(this) { draft, e -> draft.typed(e) }

    private fun digit(d: Int) = CombatRoundEvent.HpDigit(d)

    @Test
    fun `plus sums several numbers`() {
        val draft =
            HpDraft(HitPointMode.DAMAGE).keys(
                digit(7),
                CombatRoundEvent.HpPlus,
                digit(4),
                CombatRoundEvent.HpPlus,
                digit(3),
            )
        assertEquals(14, draft.expr.value())
        assertEquals("7 + 4 + 3", draft.expr.display())
    }

    @Test
    fun `a trailing plus keeps the sum`() {
        val draft = HpDraft(HitPointMode.HEAL).keys(digit(1), digit(2), CombatRoundEvent.HpPlus)
        assertEquals(12, draft.expr.value())
    }

    @Test
    fun `clear and backspace edit the sum`() {
        val draft = HpDraft(HitPointMode.DAMAGE).keys(digit(5), CombatRoundEvent.HpPlus, digit(9))
        assertEquals(5, draft.typed(CombatRoundEvent.HpBackspace).expr.value())
        assertEquals("", draft.typed(CombatRoundEvent.HpCleared).expr.raw)
    }

    @Test
    fun `other events leave the draft as it is`() {
        val draft = HpDraft(HitPointMode.DAMAGE).keys(digit(5))
        assertEquals(draft, draft.typed(CombatRoundEvent.HpApplied))
    }
}

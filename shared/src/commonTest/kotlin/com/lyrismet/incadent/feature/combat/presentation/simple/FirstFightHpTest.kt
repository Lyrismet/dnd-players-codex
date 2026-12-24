package com.lyrismet.incadent.feature.combat.presentation.simple

import com.lyrismet.incadent.feature.codex.domain.repository.quickPartyMember
import com.lyrismet.incadent.feature.me.domain.HitPointMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FirstFightHpTest {
    @Test
    fun `damage before the maximum is known saves it as the maximum and the hit points`() {
        val saved = quickPartyMember("Мира").withFirstFightHp(HitPointMode.DAMAGE, 50)
        assertEquals(50 to 50, saved?.hpMax to saved?.hpCurrent)
    }

    @Test
    fun `a character with a maximum is left to the vitals write`() {
        val member = quickPartyMember("Мира").copy(hpMax = 50, hpCurrent = 50)
        assertNull(member.withFirstFightHp(HitPointMode.DAMAGE, 7))
    }
}

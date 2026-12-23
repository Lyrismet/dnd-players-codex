package com.lyrismet.incadent.feature.me.domain

import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HitPointsTest {
    private val vitals = CharacterVitals(hpMax = 28, hpCurrent = 22, tempHp = 3)

    @Test
    fun `damage is soaked by temporary hit points first`() {
        val after = vitals.hit(HitPointMode.DAMAGE, 5)
        assertEquals(20, after.hpCurrent)
        assertEquals(0, after.tempHp)
    }

    @Test
    fun `damage smaller than the temporary hit points leaves the real ones`() {
        val after = vitals.hit(HitPointMode.DAMAGE, 2)
        assertEquals(22, after.hpCurrent)
        assertEquals(1, after.tempHp)
    }

    @Test
    fun `damage cannot take the hit points below zero`() {
        assertEquals(0, vitals.hit(HitPointMode.DAMAGE, 999).hpCurrent)
    }

    @Test
    fun `healing stops at the maximum`() {
        assertEquals(28, vitals.hit(HitPointMode.HEAL, 100).hpCurrent)
    }

    @Test
    fun `healing from zero starts the death saves over`() {
        val down = vitals.copy(hpCurrent = 0, deathSavesSuccess = 2, deathSavesFailure = 1)
        val up = down.hit(HitPointMode.HEAL, 4)
        assertEquals(4, up.hpCurrent)
        assertEquals(0, up.deathSavesSuccess)
        assertEquals(0, up.deathSavesFailure)
    }

    @Test
    fun `temporary hit points are set and not added`() {
        assertEquals(7, vitals.hit(HitPointMode.TEMP, 7).tempHp)
    }

    @Test
    fun `three failures mean dead and three successes mean stable`() {
        assertEquals(DeathSaveState.DYING, vitals.deathSaveState())
        assertEquals(DeathSaveState.DEAD, vitals.copy(deathSavesFailure = 3).deathSaveState())
        assertEquals(DeathSaveState.STABLE, vitals.copy(deathSavesSuccess = 3).deathSaveState())
    }

    @Test
    fun `a character is down only with a maximum and nothing left`() {
        assertTrue(vitals.copy(hpCurrent = 0).isDown)
        assertFalse(vitals.isDown)
        assertFalse(CharacterVitals(hpMax = null, hpCurrent = 0).isDown)
    }

    @Test
    fun `a death save dot moves the count to it and the last one empties it`() {
        assertEquals(2, 0.withDeathSaveDot(1))
        assertEquals(1, 2.withDeathSaveDot(1))
        assertEquals(0, 1.withDeathSaveDot(0))
    }

    @Test
    fun `missing hit points are what heals to the maximum and leave the temporary ones`() {
        assertEquals(6, vitals.missingHp)
        val after = vitals.hit(HitPointMode.HEAL, checkNotNull(vitals.missingHp))
        assertEquals(28, after.hpCurrent)
        assertEquals(3, after.tempHp)
    }

    @Test
    fun `missing hit points are none without a maximum and zero when full`() {
        assertEquals(null, CharacterVitals(hpMax = null, hpCurrent = null).missingHp)
        assertEquals(0, CharacterVitals(hpMax = 28, hpCurrent = 28).missingHp)
        assertEquals(28, CharacterVitals(hpMax = 28, hpCurrent = 0).missingHp)
    }

    @Test
    fun `a typed maximum becomes exact and the hit points left never exceed it`() {
        val approx = vitals.copy(hpMaxApprox = true)
        val raised = approx.hit(HitPointMode.MAX, 40)
        assertEquals(40, raised.hpMax)
        assertEquals(22, raised.hpCurrent)
        assertFalse(raised.hpMaxApprox)
        assertEquals(10, vitals.hit(HitPointMode.MAX, 10).hpCurrent)
    }

    @Test
    fun `an empty typed maximum changes nothing`() {
        assertEquals(vitals, vitals.hit(HitPointMode.MAX, 0))
    }

    @Test
    fun `a typed maximum on a full character keeps it full`() {
        val full = CharacterVitals(hpMax = null, hpCurrent = null).hit(HitPointMode.MAX, 30)
        assertEquals(30, full.hpMax)
        assertEquals(30, full.currentHp)
    }

    @Test
    fun `damage typed in a fight without a maximum sets the maximum and the hit points`() {
        val after = CharacterVitals(hpMax = null, hpCurrent = null).hitInFight(HitPointMode.DAMAGE, 50)
        assertEquals(50, after.hpMax)
        assertEquals(50, after.hpCurrent)
    }

    @Test
    fun `a fight keypad with a maximum changes only the hit points left`() {
        val after = vitals.hitInFight(HitPointMode.DAMAGE, 5)
        assertEquals(28, after.hpMax)
        assertEquals(20, after.hpCurrent)
    }
}

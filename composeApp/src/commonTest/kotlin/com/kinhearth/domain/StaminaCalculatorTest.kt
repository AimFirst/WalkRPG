package com.kinhearth.domain

import com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StaminaCalculatorTest {

    @Test
    fun maxStaminaAndRegenMultiplierScaleWithCozyBedLevels1To5() {
        assertEquals(100, StaminaCalculator.maxStaminaForCozyBed(1))
        assertEquals(125, StaminaCalculator.maxStaminaForCozyBed(2))
        assertEquals(150, StaminaCalculator.maxStaminaForCozyBed(3))
        assertEquals(175, StaminaCalculator.maxStaminaForCozyBed(4))
        assertEquals(200, StaminaCalculator.maxStaminaForCozyBed(5))

        assertEquals(1.0, StaminaCalculator.regenMultiplierForCozyBed(1), 1e-6)
        assertEquals(1.4, StaminaCalculator.regenMultiplierForCozyBed(5), 1e-6)

        // Clamps out-of-range inputs cleanly
        assertEquals(100, StaminaCalculator.maxStaminaForCozyBed(0))
        assertEquals(200, StaminaCalculator.maxStaminaForCozyBed(9))
    }

    @Test
    fun passiveTimeRegenGrantsOnePerSixMinutesAndPreservesSubIntervalTimestamps() {
        val sixMinutesMillis = 360_000L

        // 0 elapsed -> no points gained, 360s until next point
        val atZero = StaminaCalculator.computeCurrentStamina(
            storedStamina = 10,
            staminaUpdatedAtEpochMillis = 1_000L,
            nowEpochMillis = 1_000L,
            cozyBedLevel = 1,
        )
        assertEquals(10, atZero.currentStamina)
        assertEquals(360L, atZero.secondsUntilNextPoint)
        assertEquals(0, atZero.bountiesReady)

        // 3 minutes -> still 10 stamina, effective timestamp stays 1_000L so progress isn't lost
        val atThreeMin = StaminaCalculator.computeCurrentStamina(
            storedStamina = 10,
            staminaUpdatedAtEpochMillis = 1_000L,
            nowEpochMillis = 1_000L + 180_000L,
            cozyBedLevel = 1,
        )
        assertEquals(10, atThreeMin.currentStamina)
        assertEquals(1_000L, atThreeMin.effectiveUpdatedAtEpochMillis)
        assertEquals(180L, atThreeMin.secondsUntilNextPoint)

        // 9 minutes -> +1 point (at 6m), timestamp advances cleanly to 1_000 + 360_000 (preserving 3m partial)
        val atNineMin = StaminaCalculator.computeCurrentStamina(
            storedStamina = 10,
            staminaUpdatedAtEpochMillis = 1_000L,
            nowEpochMillis = 1_000L + sixMinutesMillis + 180_000L,
            cozyBedLevel = 1,
        )
        assertEquals(11, atNineMin.currentStamina)
        assertEquals(1_000L + sixMinutesMillis, atNineMin.effectiveUpdatedAtEpochMillis)
        assertEquals(180L, atNineMin.secondsUntilNextPoint)

        // Offline 10 hours -> capped cleanly at 100 base cap
        val afterOffline = StaminaCalculator.computeCurrentStamina(
            storedStamina = 25,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 10L * 3_600_000L,
            cozyBedLevel = 1,
        )
        assertEquals(100, afterOffline.currentStamina)
        assertEquals(4, afterOffline.bountiesReady)
        assertNull(afterOffline.secondsUntilNextPoint)
    }

    @Test
    fun stepSyncRechargesOnePer75StepsWithRemainderCarryoverAndDualCapsCleanly() {
        // 50 steps -> 0 stamina, remainder 50
        val firstSync = StaminaCalculator.applyStepSync(
            storedStamina = 20,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 0L,
            stepsSynced = 50L,
            cozyBedLevel = 1,
            stepRemainder = 0,
        )
        assertEquals(20, firstSync.staminaAfter)
        assertEquals(0, firstSync.stepRechargeGained)
        assertEquals(50, firstSync.nextStepRemainder)

        // +50 more steps (total 100) -> +1 stamina, remainder 25
        val secondSync = StaminaCalculator.applyStepSync(
            storedStamina = firstSync.staminaAfter,
            staminaUpdatedAtEpochMillis = firstSync.updatedAtEpochMillis,
            nowEpochMillis = 0L,
            stepsSynced = 50L,
            cozyBedLevel = 1,
            stepRemainder = firstSync.nextStepRemainder,
        )
        assertEquals(21, secondSync.staminaAfter)
        assertEquals(1, secondSync.stepRechargeGained)
        assertEquals(25, secondSync.nextStepRemainder)

        // 1,875 steps in one walk -> exact +25 stamina (1 full skirmish)
        val fullSkirmishWalk = StaminaCalculator.applyStepSync(
            storedStamina = 0,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 0L,
            stepsSynced = 1_875L,
            cozyBedLevel = 1,
            stepRemainder = 0,
        )
        assertEquals(25, fullSkirmishWalk.stepRechargeGained)
        assertEquals(25, fullSkirmishWalk.staminaAfter)
        assertEquals(0, fullSkirmishWalk.nextStepRemainder)
        assertEquals(1, fullSkirmishWalk.bountiesReadyAfter)

        // Combined time (+5 from 30m) + steps (+2 from 150 steps) capped cleanly at 100
        val combinedCap = StaminaCalculator.applyStepSync(
            storedStamina = 95,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 30L * 60_000L,
            stepsSynced = 150L,
            cozyBedLevel = 1,
            stepRemainder = 50,
        )
        assertEquals(5, combinedCap.timeRegenGained)
        assertEquals(0, combinedCap.stepRechargeGained)
        assertEquals(100, combinedCap.staminaAfter)
        assertEquals(0, combinedCap.nextStepRemainder)
    }

    @Test
    fun spendForSkirmishAndRestoreFromStewEnforceCostAndCapBounds() {
        val afterSpend = StaminaCalculator.spendForSkirmish(
            storedStamina = 55,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 0L,
            cozyBedLevel = 1,
            stepRemainder = 40,
        )
        assertEquals(30, afterSpend.staminaAfter)
        assertEquals(1, afterSpend.bountiesReadyAfter)
        assertEquals(40, afterSpend.nextStepRemainder)

        assertFailsWith<IllegalArgumentException> {
            StaminaCalculator.spendForSkirmish(
                storedStamina = 24,
                staminaUpdatedAtEpochMillis = 0L,
                nowEpochMillis = 0L,
                cozyBedLevel = 1,
            )
        }

        val afterStew = StaminaCalculator.restoreFromStew(
            storedStamina = 70,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 0L,
            cozyBedLevel = 1,
        )
        assertEquals(100, afterStew.staminaAfter)
        assertTrue(afterStew.bountiesReadyAfter == 4)
    }
}

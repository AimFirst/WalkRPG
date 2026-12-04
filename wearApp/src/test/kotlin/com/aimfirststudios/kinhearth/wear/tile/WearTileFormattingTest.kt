package com.aimfirststudios.kinhearth.wear.tile

import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals

class WearTileFormattingTest {

    @Test
    fun formatsStepsPartnerAndStaminaForGlanceableTile() {
        val snapshot = WearStateSnapshot(
            todaySteps = 4_250,
            stepGoal = 6_000,
            activeHexName = "Whispering Woods",
            partnerPetName = "Bramble",
            partnerPetStage = "Juvenile",
            currentStamina = 80,
            maxStamina = 100,
            bountiesReady = 3,
            masteryStars = 2,
        )

        assertEquals("Whispering Woods ★★☆", snapshot.hexTitleWithStars)
        assertEquals("4,250 steps", WearTileFormatter.formatStepCount(snapshot.todaySteps))
        assertEquals(
            "4,250 / 6,000 steps",
            WearTileFormatter.formatStepsAgainstGoal(snapshot.todaySteps, snapshot.stepGoal),
        )
        assertEquals("Bramble • Juvenile", WearTileFormatter.formatPartnerLine(snapshot))
        assertEquals("Stamina 80/100 • 3 Bounties", WearTileFormatter.formatStaminaLine(snapshot))
        assertEquals("3 Bounties Ready", WearTileFormatter.formatBountiesLine(snapshot))
    }
}

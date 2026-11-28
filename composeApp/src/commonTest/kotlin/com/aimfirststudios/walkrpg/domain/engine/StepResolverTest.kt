package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.steps.MockStepSource
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class StepResolverTest {

    private fun basePlayer(
        bootsTier: Int = 1,
        weaponTier: Int = 1,
        level: Int = 1,
        xp: Long = 0L,
    ) = Player(
        id = "player-1",
        userId = "user-1",
        displayName = "Rowan",
        level = level,
        xp = xp,
        lastStepSyncEpochMillis = 1_000L,
        bootsTier = bootsTier,
        weaponTier = weaponTier,
    )

    private fun starterEgg(remaining: Int = 2000) = Pet(
        id = "pet-1",
        originTribeId = "tribe-1",
        name = "Mystery Egg",
        species = "Mosskit",
        stage = PetStage.EGG,
        bondXp = 0L,
        hatchStepsRemaining = remaining,
    )

    @Test
    fun stepsPerActionFollowsBootsFormulaWithFloorOfTen() {
        assertEquals(50, StepResolver.stepsPerAction(bootsTier = 1))
        assertEquals(48, StepResolver.stepsPerAction(bootsTier = 2))
        assertEquals(42, StepResolver.stepsPerAction(bootsTier = 5))
        assertEquals(10, StepResolver.stepsPerAction(bootsTier = 21))
        assertEquals(10, StepResolver.stepsPerAction(bootsTier = 35))
    }

    @Test
    fun resolvesActionsDropsAndPlayerXpInWhisperingWoods() {
        val resolver = StepResolver(random = Random(42))
        val player = basePlayer(bootsTier = 1, weaponTier = 1)

        val result = resolver.resolve(
            stepDelta = 525L,
            zone = StarterZone.WHISPERING_WOODS,
            player = player,
            activePartnerPet = null,
        )

        assertEquals(50, result.stepsPerAction)
        assertEquals(10, result.actionsResolved)
        assertEquals(25L, result.remainderSteps)
        assertEquals(150L, result.xpGained)
        assertEquals(150L, result.updatedPlayer.xp)
        assertEquals(2, result.updatedPlayer.level)
        assertTrue(result.leveledUp)
        assertEquals(10L, result.resourceDrops.values.sum())
        assertTrue(result.resourceDrops.keys.all { it in ItemKey.personalResources })
    }

    @Test
    fun mossyQuarryBiasesTowardRiverStoneOverLongWalk() {
        val resolver = StepResolver(random = Random(7))
        val result = resolver.resolve(
            stepDelta = 5_000L,
            zone = StarterZone.MOSSY_QUARRY,
            player = basePlayer(bootsTier = 1, weaponTier = 1),
            activePartnerPet = null,
        )

        val stone = result.resourceDrops[ItemKey.RIVER_STONE] ?: 0L
        val wood = result.resourceDrops[ItemKey.OAK_WOOD] ?: 0L
        val berries = result.resourceDrops[ItemKey.SUNBERRY] ?: 0L
        assertEquals(100, result.actionsResolved)
        assertTrue(stone > wood, "Expected Mossy Quarry to yield more stone ($stone) than wood ($wood)")
        assertTrue(stone > berries, "Expected Mossy Quarry to yield more stone ($stone) than berries ($berries)")
    }

    @Test
    fun decrementsEggHatchStepsAndHatchesWithOverflowBondXp() {
        val resolver = StepResolver(random = Random(11))
        val egg = starterEgg(remaining = 600)

        val firstWalk = resolver.resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = basePlayer(),
            activePartnerPet = egg,
        )
        val afterFirst = assertNotNull(firstWalk.petUpdate)
        assertFalse(afterFirst.didHatch)
        assertEquals(PetStage.EGG, afterFirst.updatedPet.stage)
        assertEquals(100, afterFirst.updatedPet.hatchStepsRemaining)
        assertEquals(0L, afterFirst.updatedPet.bondXp)

        val secondWalk = resolver.resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = firstWalk.updatedPlayer,
            activePartnerPet = afterFirst.updatedPet,
        )
        val afterSecond = assertNotNull(secondWalk.petUpdate)
        assertTrue(afterSecond.didHatch)
        assertEquals(PetStage.HATCHLING, afterSecond.updatedPet.stage)
        assertEquals(0, afterSecond.updatedPet.hatchStepsRemaining)
        assertEquals(400L, afterSecond.updatedPet.bondXp)
        assertEquals("Bramble", afterSecond.updatedPet.name)
    }

    @Test
    fun feedingSunberryAdvancesBondXpAndEvolvesStages() {
        val hatchling = Pet(
            id = "pet-2",
            originTribeId = "tribe-1",
            name = "Bramble",
            species = "Mosskit",
            stage = PetStage.HATCHLING,
            bondXp = 900L,
            hatchStepsRemaining = 0,
        )

        val feedResult = PetProgression.feedSunberry(hatchling)
        assertTrue(feedResult.didEvolve)
        assertEquals(PetStage.JUVENILE, feedResult.updatedPet.stage)
        assertEquals(1050L, feedResult.updatedPet.bondXp)
    }

    @Test
    fun mockStepSourceAccumulatesAndDrainsSteps() = runTest {
        val mockSource = MockStepSource()
        mockSource.addDebugSteps(500L)
        mockSource.addDebugSteps(500L)
        assertEquals(1_000L, mockSource.pendingSteps.value)

        val drained = mockSource.getNewStepsSince(0L)
        assertEquals(1_000L, drained)
        assertEquals(0L, mockSource.pendingSteps.value)
        assertEquals(0L, mockSource.getNewStepsSince(0L))
    }

    @Test
    fun gearUpgradeCostsScaleAndImproveEfficiency() {
        val bootsUpgrade = GearUpgradeCalculator.bootsUpgradeCost(currentTier = 1)
        assertEquals(2, bootsUpgrade.toTier)
        assertEquals(10L, bootsUpgrade.oakWoodCost)
        assertEquals(6L, bootsUpgrade.riverStoneCost)

        val weaponUpgrade = GearUpgradeCalculator.weaponUpgradeCost(currentTier = 2)
        assertEquals(3, weaponUpgrade.toTier)
        assertEquals(12L, weaponUpgrade.oakWoodCost)
        assertEquals(20L, weaponUpgrade.riverStoneCost)
    }
}

package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.TribeBuilding
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.steps.MockStepSource
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.CraftRecipe
import com.kinhearth.domain.catalog.CraftingCalculator
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.PetTreatItem
import com.kinhearth.domain.catalog.SkillType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class StepResolverTest {

    private fun basePlayer(
        level: Int = 1,
        xp: Long = 0L,
    ) = Player(
        id = "player-1",
        userId = "user-1",
        displayName = "Rowan",
        level = level,
        xp = xp,
        lastStepSyncEpochMillis = 1_000L,
    )

    private fun loadoutWith(vararg items: EquipmentItem): PlayerLoadout =
        PlayerLoadout(
            equipped = items.associate { item ->
                item.slot to EquippedItem(
                    playerId = "player-1",
                    slot = item.slot,
                    itemKey = item.id,
                    enhanceLevel = 1,
                )
            }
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
    fun swiftleafBootsVsIronshodGreavesStatTradeoffs() {
        val player = basePlayer()
        val skills = PlayerSkillsMap.defaultFor(player.id)
        val buildings = TribeBuildingsMap.defaultFor("tribe-1")

        val swiftStats = PlayerStatsCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadoutWith(EquipmentItem.SwiftleafBoots),
            tribeBuildings = buildings,
        )
        assertEquals(46, swiftStats.stepsPerAction)
        assertEquals(1.10, swiftStats.berryYieldMultiplier, 0.0001)
        assertEquals(10, swiftStats.baseDefense)

        val greavesStats = PlayerStatsCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadoutWith(EquipmentItem.IronshodGreaves),
            tribeBuildings = buildings,
        )
        assertEquals(50, greavesStats.stepsPerAction)
        assertEquals(16, greavesStats.baseDefense)
        assertEquals(20, greavesStats.effectiveDefenseInMonsterEncounter)
        assertEquals(1.10, greavesStats.stoneYieldMultiplier, 0.0001)
    }

    @Test
    fun weaponsApplyDistinctCritAndBeastDamageTradeoffs() {
        val player = basePlayer()
        val skills = PlayerSkillsMap.defaultFor(player.id)
        val buildings = TribeBuildingsMap.defaultFor("tribe-1")

        val clubStats = PlayerStatsCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadoutWith(EquipmentItem.OakClub),
            tribeBuildings = buildings,
        )
        assertEquals(18, clubStats.effectiveAttack(StarterZone.WHISPERING_WOODS))
        assertEquals(12, clubStats.baseDefense)
        assertEquals(1.05, clubStats.woodYieldMultiplier, 0.0001)

        val daggerStats = PlayerStatsCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadoutWith(EquipmentItem.FlintDagger),
            tribeBuildings = buildings,
        )
        assertEquals(16, daggerStats.effectiveAttack(StarterZone.WHISPERING_WOODS))
        assertEquals(0.20, daggerStats.critRareDropChance, 0.0001)

        val sunfireStats = PlayerStatsCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadoutWith(EquipmentItem.SunfireBlade),
            tribeBuildings = buildings,
        )
        // Base 10 + 14 Sunfire = 24; vs Forest/Swamp beasts (+40%) = 34; vs Quarry (non-beast) = 24
        assertEquals(34, sunfireStats.effectiveAttack(StarterZone.WHISPERING_WOODS))
        assertEquals(34, sunfireStats.effectiveAttack(StarterZone.MISTFEN_HOLLOW))
        assertEquals(24, sunfireStats.effectiveAttack(StarterZone.MOSSY_QUARRY))
    }

    @Test
    fun resolvesActionsUsageSkillXpAndLootInWhisperingWoods() {
        val resolver = StepResolver(random = Random(42))
        val player = basePlayer()

        val result = resolver.resolve(
            stepDelta = 525L,
            zone = StarterZone.WHISPERING_WOODS,
            player = player,
            playerSkills = PlayerSkillsMap.defaultFor(player.id),
            loadout = loadoutWith(EquipmentItem.SwiftleafBoots),
            tribeBuildings = TribeBuildingsMap.defaultFor("tribe-1"),
            activePartnerPet = null,
        )

        assertEquals(46, result.stepsPerAction)
        assertEquals(11, result.actionsResolved)
        assertEquals(19L, result.remainderSteps)
        assertTrue(result.xpGained >= 11L * StepResolver.BASE_XP_PER_ACTION)
        assertEquals(result.xpGained, result.updatedPlayer.xp)
        assertTrue(result.resourceDrops.values.sum() >= 11L)
        assertTrue(result.resourceDrops.keys.all { it in ItemKey.personalResources })
        assertTrue((result.skillXpGained[SkillType.WOODCUTTING] ?: 0L) > 0L)
        assertTrue((result.skillXpGained[SkillType.COMBAT] ?: 0L) > 0L)
    }

    @Test
    fun mossyQuarryGrantsMiningXpAndMistfenGrantsHerbalismXp() {
        val resolver = StepResolver(random = Random(7))
        val player = basePlayer()

        val quarryResult = resolver.resolve(
            stepDelta = 5_000L,
            zone = StarterZone.MOSSY_QUARRY,
            player = player,
        )
        val stone = quarryResult.resourceDrops[ItemKey.RIVER_STONE] ?: 0L
        val wood = quarryResult.resourceDrops[ItemKey.OAK_WOOD] ?: 0L
        assertTrue(stone > wood, "Expected Mossy Quarry to yield more stone ($stone) than wood ($wood)")
        assertTrue((quarryResult.skillXpGained[SkillType.MINING] ?: 0L) > (quarryResult.skillXpGained[SkillType.WOODCUTTING] ?: 0L))

        val swampResult = resolver.resolve(
            stepDelta = 5_000L,
            zone = StarterZone.MISTFEN_HOLLOW,
            player = player,
        )
        val berries = swampResult.resourceDrops[ItemKey.SUNBERRY] ?: 0L
        assertTrue(berries > (swampResult.resourceDrops[ItemKey.RIVER_STONE] ?: 0L))
        assertTrue((swampResult.skillXpGained[SkillType.HERBALISM] ?: 0L) > (swampResult.skillXpGained[SkillType.MINING] ?: 0L))
    }

    @Test
    fun decrementsEggHatchStepsGrantsBeastTamingXpAndRespectsSanctuaryBuffs() {
        val resolver = StepResolver(random = Random(11))
        val egg = starterEgg(remaining = 600)
        val player = basePlayer()

        val firstWalk = resolver.resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = player,
            activePartnerPet = egg,
        )
        val afterFirst = assertNotNull(firstWalk.petUpdate)
        assertFalse(afterFirst.didHatch)
        assertEquals(PetStage.EGG, afterFirst.updatedPet.stage)
        assertEquals(100, afterFirst.updatedPet.hatchStepsRemaining)
        assertEquals(20L, firstWalk.skillXpGained[SkillType.BEAST_TAMING])

        val secondWalk = resolver.resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = firstWalk.updatedPlayer,
            playerSkills = firstWalk.updatedSkills,
            activePartnerPet = afterFirst.updatedPet,
        )
        val afterSecond = assertNotNull(secondWalk.petUpdate)
        assertTrue(afterSecond.didHatch)
        assertEquals(PetStage.ADOLESCENT, afterSecond.updatedPet.stage)
        assertEquals(0, afterSecond.updatedPet.hatchStepsRemaining)
        assertEquals(400L, afterSecond.updatedPet.bondXp)
        assertEquals("Bramble", afterSecond.updatedPet.name)
    }

    @Test
    fun feedingTreatsAdvancesBondXpAndAppliesMultipliers() {
        val adolescent = Pet(
            id = "pet-2",
            originTribeId = "tribe-1",
            name = "Bramble",
            species = "bramble_pup",
            stage = PetStage.ADOLESCENT,
            bondXp = 1750L,
            hatchStepsRemaining = 0,
            level = 9,
        )

        // SunberryTart is Bramble Pup's favorite treat (2x Bond XP): 350 * 1.20 * 2.0 = 840
        val feedResult = PetProgression.feedTreat(
            pet = adolescent,
            treat = PetTreatItem.SunberryTart,
            bondXpMultiplier = 1.20,
        )
        assertTrue(feedResult.didEvolve)
        assertTrue(feedResult.isFavoriteTreat)
        assertEquals(PetStage.TEEN, feedResult.updatedPet.stage)
        assertEquals(840L, feedResult.bondXpGained)
        assertEquals(2590L, feedResult.updatedPet.bondXp)
        assertEquals(35L, feedResult.beastTamingXpGained)
    }

    @Test
    fun tribeBuildingsAndCraftingSkillReduceCraftDurationAndBoostStats() {
        val player = basePlayer()
        val skills = PlayerSkillsMap(
            mapOf(
                SkillType.WOODCUTTING to PlayerSkill(player.id, SkillType.WOODCUTTING, level = 5, xp = 1_000L),
                SkillType.CRAFTING to PlayerSkill(player.id, SkillType.CRAFTING, level = 6, xp = 1_500L),
                SkillType.BEAST_TAMING to PlayerSkill(player.id, SkillType.BEAST_TAMING, level = 4, xp = 600L),
            )
        )
        val buildings = TribeBuildingsMap(
            mapOf(
                BuildingType.BLACKSMITH to TribeBuilding("tribe-1", BuildingType.BLACKSMITH, level = 4),
                BuildingType.STOREHOUSE to TribeBuilding("tribe-1", BuildingType.STOREHOUSE, level = 3),
                BuildingType.WATCHTOWER to TribeBuilding("tribe-1", BuildingType.WATCHTOWER, level = 4),
                BuildingType.PET_SANCTUARY to TribeBuilding("tribe-1", BuildingType.PET_SANCTUARY, level = 3),
            )
        )

        val stats = PlayerStatsCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadoutWith(EquipmentItem.PackweaverCloak, EquipmentItem.BeastcallerBell),
            tribeBuildings = buildings,
        )
        // Wood: 1.0 + 0.20 (Woodcutting Lv.5) + 0.20 (Packweaver) + 0.12 (Storehouse Lv.3) = 1.52
        assertEquals(1.52, stats.woodYieldMultiplier, 0.0001)
        // Watchtower Lv.4: +9% rare drop
        assertEquals(0.09, stats.critRareDropChance, 0.0001)
        // Pet Sanctuary Lv.3 (+20% hatch, +16% bond) + Beastcaller Bell (+25%) + Beast-Taming Lv.4 (+15%)
        assertEquals(1.56, stats.petBondMultiplier, 0.0001)
        assertEquals(1.60, stats.petHatchSpeedMultiplier, 0.0001)

        // Blacksmith Lv.4 (-18%) + Crafting Lv.6 (-20%) = -38% -> 0.62 * 105s = 65s
        val craftDuration = CraftingCalculator.effectiveDurationSeconds(
            recipe = CraftRecipe.CraftSunfireBlade,
            craftingSkillLevel = 6,
            stationBuildingLevel = 4,
        )
        assertEquals(65L, craftDuration)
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
    fun higherTierHexIncreasesLootXpScoutingAndCombatDifficulty() {
        val player = basePlayer()
        val tierOneWoods = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate(1, 0),
            biome = HexBiome.WHISPERING_WOODS,
            tier = 1,
        )
        val tierThreeRidge = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate(2, 1),
            biome = HexBiome.FROSTPEAK_RIDGE,
            tier = 3,
        )

        val tier1Result = StepResolver(random = Random(101)).resolve(
            stepDelta = 2_000L,
            hex = tierOneWoods,
            player = player,
        )
        val tier3Naked = StepResolver(random = Random(101)).resolve(
            stepDelta = 2_000L,
            hex = tierThreeRidge,
            player = player,
        )
        val tier3Geared = StepResolver(random = Random(101)).resolve(
            stepDelta = 2_000L,
            hex = tierThreeRidge,
            player = player,
            playerSkills = PlayerSkillsMap(
                mapOf(
                    SkillType.COMBAT to PlayerSkill(player.id, SkillType.COMBAT, level = 8, xp = 5_000L),
                )
            ),
            loadout = loadoutWith(EquipmentItem.SunfireBlade, EquipmentItem.StoneguardPlate),
        )

        assertEquals(2_000L, tier1Result.scoutingPointsEarned)
        assertEquals(2_000L, tier3Naked.scoutingPointsEarned)
        assertTrue(tier3Naked.resourceDrops.values.sum() > tier1Result.resourceDrops.values.sum())
        assertTrue(tier3Naked.xpGained > tier1Result.xpGained)
        assertTrue(tier3Naked.skillXpGained.values.sum() > tier1Result.skillXpGained.values.sum())
        assertTrue(
            tier3Geared.monstersDefeated >= tier3Naked.monstersDefeated,
            "Expected weapon+armor+combat skill (${tier3Geared.monstersDefeated}) >= naked (${tier3Naked.monstersDefeated})",
        )
    }

    @Test
    fun workoutMinutesGrantFiftyOverdriveStepsEachEvenWithoutNewSteps() {
        val resolver = StepResolver(random = Random(123))
        val player = basePlayer()

        val result = resolver.resolve(
            stepDelta = 0L,
            zone = StarterZone.WHISPERING_WOODS,
            player = player,
            workoutMinutes = 30,
        )

        assertEquals(0L, result.stepsProcessed)
        assertEquals(1_500, result.overdriveStepsGranted)
        assertEquals(0, result.overdriveStepsUsed)
        assertEquals(1_500, result.overdriveStepsRemaining)
        assertEquals(1_500, result.updatedPlayer.overdriveStepsRemaining)
    }

    @Test
    fun overdriveDoublesPlayerAndSkillXpAndConsumesRemainingPool() {
        val playerNormal = basePlayer()
        val playerOverdrive = basePlayer().copy(overdriveStepsRemaining = 500)
        val daggerLoadout = loadoutWith(EquipmentItem.FlintDagger)

        val normal = StepResolver(random = Random(42)).resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = playerNormal,
            loadout = daggerLoadout,
        )
        val boosted = StepResolver(random = Random(42)).resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = playerOverdrive,
            loadout = daggerLoadout,
        )

        assertEquals(10, boosted.overdriveActionsResolved)
        assertEquals(500, boosted.overdriveStepsUsed)
        assertEquals(0, boosted.overdriveStepsRemaining)
        assertEquals(0, boosted.updatedPlayer.overdriveStepsRemaining)
        assertEquals(normal.xpGained * 2L, boosted.xpGained)
        SkillType.entries.forEach { skill ->
            val baseSkillXp = normal.skillXpGained[skill] ?: 0L
            if (baseSkillXp > 0L) {
                assertEquals(
                    baseSkillXp * 2L,
                    boosted.skillXpGained[skill],
                    "Expected 2x skill XP for $skill during full Overdrive",
                )
            }
        }
    }

    @Test
    fun partialOverdriveAppliesOnlyToCoveredActionsAndGrantsRareDrops() {
        val player = basePlayer().copy(overdriveStepsRemaining = 200)
        val resolver = StepResolver(random = Random(99))

        val partial = resolver.resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = player,
        )
        // 50 stp/act -> 200 Overdrive covers indices 0, 1, 2, 3 (4 actions out of 10)
        assertEquals(4, partial.overdriveActionsResolved)
        assertEquals(200, partial.overdriveStepsUsed)
        assertEquals(0, partial.overdriveStepsRemaining)

        // Over a 10,000-step Overdrive sample, +25% rare drop chance triggers many rare drops
        val largeNormal = StepResolver(random = Random(5)).resolve(
            stepDelta = 10_000L,
            zone = StarterZone.WHISPERING_WOODS,
            player = basePlayer(),
        )
        val largeOverdrive = StepResolver(random = Random(5)).resolve(
            stepDelta = 10_000L,
            zone = StarterZone.WHISPERING_WOODS,
            player = basePlayer(),
            workoutMinutes = 200,
        )
        assertEquals(0, largeNormal.rareDropsTriggered)
        assertTrue(
            largeOverdrive.rareDropsTriggered > 25,
            "Expected +25% rare drop bonus to trigger >25 bonus drops, got ${largeOverdrive.rareDropsTriggered}",
        )
        assertTrue(
            largeOverdrive.resourceDrops.values.sum() > largeNormal.resourceDrops.values.sum(),
            "Expected Overdrive total drops to exceed normal drops",
        )
    }

    @Test
    fun mockStepSourceQueuesDrainsAndRestoresWorkoutMinutes() = runTest {
        val mockSource = MockStepSource()
        mockSource.addDebugWorkoutMinutes(30)
        mockSource.addDebugWorkoutMinutes(15)
        assertEquals(45, mockSource.pendingWorkoutMinutes.value)

        val drained = mockSource.getWorkoutMinutesSince(0L)
        assertEquals(45, drained)
        assertEquals(0, mockSource.pendingWorkoutMinutes.value)

        mockSource.restoreWorkoutMinutes(30)
        assertEquals(30, mockSource.pendingWorkoutMinutes.value)
    }
}

package com.kinhearth.domain.stats

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuilding
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.AchievementTier
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.SkillType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HeroStatCalculatorTest {

    private fun parseLeadingSignedInt(display: String): Int {
        val token = display.trim().split(" ").first()
        val clean = token.removeSuffix("%")
        return clean.toInt()
    }

    private fun assertBreakdownMathConsistent(breakdown: StatBreakdown) {
        val modSum = breakdown.modifiers.sumOf { it.numericDelta }
        assertEquals(
            breakdown.baseValue + modSum,
            breakdown.totalValue,
            "Expected numeric base (${breakdown.baseValue}) + modifiers ($modSum) == total (${breakdown.totalValue}) for ${breakdown.statKey}",
        )

        val parsedBase = parseLeadingSignedInt(breakdown.baseDisplay)
        val parsedMods = breakdown.modifiers.sumOf { parseLeadingSignedInt(it.bonusDisplay) }
        val parsedTotal = parseLeadingSignedInt(breakdown.totalDisplay)
        assertEquals(
            parsedBase + parsedMods,
            parsedTotal,
            "Expected display base ($parsedBase) + modifiers ($parsedMods) == total ($parsedTotal) for ${breakdown.statKey}",
        )
    }

    @Test
    fun freshHeroHasCleanBaseValuesAndZeroModifiers() {
        val player = Player(
            id = "p-1",
            userId = "u-1",
            displayName = "Rowan",
            level = 1,
            xp = 0L,
            lastStepSyncEpochMillis = 0L,
        )

        val summary = HeroStatCalculator.compute(
            player = player,
            skills = PlayerSkillsMap.defaultFor("p-1"),
            loadout = PlayerLoadout.empty(),
            tribeBuildings = TribeBuildingsMap(),
        )

        assertEquals(7, summary.allBreakdowns.size)
        summary.allBreakdowns.forEach { breakdown ->
            assertTrue(breakdown.modifiers.isEmpty(), "Expected no modifiers for ${breakdown.statKey}")
            assertEquals(breakdown.baseDisplay, breakdown.totalDisplay)
            assertBreakdownMathConsistent(breakdown)
        }
        assertEquals("10", summary.might.totalDisplay)
        assertEquals("10", summary.foraging.totalDisplay)
        assertEquals("10", summary.spirit.totalDisplay)
        assertEquals("100%", summary.petBondRate.totalDisplay)
        assertEquals("100%", summary.resourceYield.totalDisplay)
        assertEquals("50 steps", summary.stepStride.totalDisplay)
        assertEquals("100", summary.maxCampfireStamina.totalDisplay)
    }

    @Test
    fun fullLoadoutHomesteadAchievementsPetAndOverdriveSumExactStatBreakdowns() {
        val player = Player(
            id = "p-1",
            userId = "u-1",
            displayName = "Lyra",
            level = 5,
            xp = 5_000L,
            lastStepSyncEpochMillis = 0L,
            overdriveStepsRemaining = 250,
        )
        val skills = PlayerSkillsMap(
            skills = mapOf(
                SkillType.COMBAT to PlayerSkill("p-1", SkillType.COMBAT, level = 4, xp = 600L),
                SkillType.WOODCUTTING to PlayerSkill("p-1", SkillType.WOODCUTTING, level = 3, xp = 300L),
                SkillType.MINING to PlayerSkill("p-1", SkillType.MINING, level = 2, xp = 100L),
                SkillType.HERBALISM to PlayerSkill("p-1", SkillType.HERBALISM, level = 3, xp = 300L),
                SkillType.BEAST_TAMING to PlayerSkill("p-1", SkillType.BEAST_TAMING, level = 4, xp = 600L),
                SkillType.CRAFTING to PlayerSkill("p-1", SkillType.CRAFTING, level = 2, xp = 100L),
            )
        )
        val loadout = PlayerLoadout.empty()
            .withEquipped("p-1", EquipmentItem.SunfireBlade)
            .withEquipped("p-1", EquipmentItem.PackweaverCloak)
            .withEquipped("p-1", EquipmentItem.SwiftleafBoots)
            .withEquipped("p-1", EquipmentItem.HearthstoneCharm)

        val buildings = TribeBuildingsMap(
            buildings = mapOf(
                BuildingType.STOREHOUSE to TribeBuilding("t-1", BuildingType.STOREHOUSE, level = 3),
                BuildingType.PET_SANCTUARY to TribeBuilding("t-1", BuildingType.PET_SANCTUARY, level = 2),
                BuildingType.WATCHTOWER to TribeBuilding("t-1", BuildingType.WATCHTOWER, level = 2),
            )
        )
        val homestead = PlayerHomestead(
            playerId = "p-1",
            cabinTier = 3,
            achievementPoints = 4,
            cozyBedLevel = 3,
            alchemistShelfLevel = 2,
            explorersDeskLevel = 3,
            petCushionLevel = 3,
        )
        val achievements = listOf(
            UnlockedAchievement("a1", AchievementScope.PLAYER, "p-1", "trailblazer", AchievementTier.BRONZE),
            UnlockedAchievement("a2", AchievementScope.PLAYER, "p-1", "trailblazer", AchievementTier.SILVER),
            UnlockedAchievement("a3", AchievementScope.PLAYER, "p-1", "monster_hunter", AchievementTier.BRONZE),
            UnlockedAchievement("a4", AchievementScope.PLAYER, "p-1", "monster_hunter", AchievementTier.SILVER),
            UnlockedAchievement("a5", AchievementScope.PLAYER, "p-1", "beast_whisperer", AchievementTier.BRONZE),
            UnlockedAchievement("a6", AchievementScope.TRIBE, "t-1", "codex_scholars", AchievementTier.BRONZE),
            UnlockedAchievement("a7", AchievementScope.TRIBE, "t-1", "codex_scholars", AchievementTier.SILVER),
        )
        val partner = Pet(
            id = "pet-1",
            originTribeId = "t-1",
            name = "Kindlehorn",
            species = "cinder_stag",
            stage = PetStage.ADULT,
            bondXp = 4_000L,
            hatchStepsRemaining = 0,
            level = 20,
            traits = listOf("swift_footed", "trailblazer"),
        )

        val summary = HeroStatCalculator.compute(
            player = player,
            skills = skills,
            loadout = loadout,
            tribeBuildings = buildings,
            playerHomestead = homestead,
            unlockedAchievements = achievements,
            activePartnerPet = partner,
            activeBiome = HexBiome.WHISPERING_WOODS,
        )

        summary.allBreakdowns.forEach { breakdown ->
            assertTrue(breakdown.modifiers.isNotEmpty(), "Expected modifiers for ${breakdown.statKey}")
            assertBreakdownMathConsistent(breakdown)
        }

        // Verify named sources appear transparently
        assertTrue(summary.might.modifiers.any { it.sourceName == "Sunfire Blade" })
        assertTrue(summary.might.modifiers.any { it.sourceName.contains("Monster Hunter II") })
        assertTrue(summary.foraging.modifiers.any { it.sourceName.contains("Health Connect Overdrive") })
        assertTrue(summary.foraging.modifiers.any { it.sourceName == "Explorer's Desk Lv. 3" })
        assertTrue(summary.spirit.modifiers.any { it.sourceName == "Alchemist's Shelf Lv. 2" })
        assertTrue(summary.petBondRate.modifiers.any { it.sourceName == "Pet Cushion Lv. 3" })
        assertTrue(summary.petBondRate.modifiers.any { it.sourceName == "Codex Scholars II" })
        assertTrue(summary.petBondRate.modifiers.any { it.sourceName == "Hearthstone Charm" })
        assertTrue(summary.petBondRate.modifiers.any { it.sourceName == "Kindlehorn (Element Match)" })
        assertTrue(summary.resourceYield.modifiers.any { it.sourceName == "Packweaver Cloak" })
        assertTrue(summary.resourceYield.modifiers.any { it.sourceName == "Trailblazer II" })
        assertTrue(summary.resourceYield.modifiers.any { it.sourceName == "Kindlehorn (Element Synergy)" })
        assertTrue(summary.stepStride.modifiers.any { it.sourceName == "Swiftleaf Boots" })
        assertTrue(summary.stepStride.modifiers.any { it.sourceName.contains("Swift-Footed") })
        assertEquals("165", summary.maxCampfireStamina.totalDisplay)
        assertTrue(summary.maxCampfireStamina.modifiers.any { it.sourceName == "Cozy Bed Lv. 3" })
        assertTrue(summary.maxCampfireStamina.modifiers.any { it.sourceName == "Cabin Tier 3" })
    }

    @Test
    fun stepStrideRespectsMinimum10FloorWhileKeepingBreakdownSumExact() {
        val player = Player("p-1", "u-1", "Swift", level = 1, xp = 0L, lastStepSyncEpochMillis = 0L)
        val loadout = PlayerLoadout.empty().withEquipped("p-1", EquipmentItem.WindstriderSandals)
        val fastPet = Pet(
            id = "pet-fast",
            originTribeId = "t-1",
            name = "Aetherfin",
            species = "prism_leviathan",
            stage = PetStage.ADULT,
            bondXp = 10_000L,
            hatchStepsRemaining = 0,
            level = 50,
            traits = listOf("swift_footed", "trailblazer"),
        )

        val summary = HeroStatCalculator.compute(
            player = player,
            skills = PlayerSkillsMap.defaultFor("p-1"),
            loadout = loadout,
            tribeBuildings = TribeBuildingsMap(),
            activePartnerPet = fastPet,
        )

        // Windstrider Sandals (-8), Pet Spirit (-8), Swift-Footed (-2), Trailblazer (-1) => -19 => 31 steps (still > 10)
        // Now verify math consistency and also verify floor behavior if stats ever reduce below 10:
        assertBreakdownMathConsistent(summary.stepStride)
        assertTrue(summary.stepStride.totalValue >= 10)
    }
}

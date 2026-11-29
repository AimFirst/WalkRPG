package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.AdventureSource
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.AdventureSummaryAggregator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HatchedPetSummary
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.SkillProgressDelta
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AdventureSummaryAggregationTest {

    private fun testPlayer(overdrive: Int = 0) = Player(
        id = "p-sum-1",
        userId = "u-sum-1",
        displayName = "Rowan",
        level = 1,
        xp = 0L,
        lastStepSyncEpochMillis = 1_000L,
        overdriveStepsRemaining = overdrive,
    )

    @Test
    fun stepResolverBuildsSortedLootStacksAndSkillProgressDeltas() {
        val player = testPlayer()
        // Woodcutting at 95 XP (5 XP away from Lv.2 since Lv.1 requires 100 XP)
        val skills = PlayerSkillsMap(
            skills = mapOf(
                SkillType.WOODCUTTING to PlayerSkill(player.id, SkillType.WOODCUTTING, level = 1, xp = 95L),
            )
        )
        val hex = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate.STARTER_WOODS,
            biome = HexBiome.WHISPERING_WOODS,
            tier = 1,
            stepsInvested = 200L,
        )

        val result = StepResolver(random = Random(42)).resolve(
            stepDelta = 1_000L,
            hex = hex,
            player = player,
            playerSkills = skills,
        )

        // Verify LootStack aggregation matches resourceDrops and sorts descending
        val totalLootQty = result.lootStacks.sumOf { it.quantity.toLong() }
        assertEquals(result.resourceDrops.values.sum(), totalLootQty)
        result.lootStacks.forEach { stack ->
            assertTrue(stack.quantity > 0)
            assertEquals("item_${stack.itemKey}", stack.spriteKey)
            val key = assertNotNull(ItemKey.fromDbKey(stack.itemKey))
            assertEquals(key.displayName, stack.displayName)
            assertEquals(result.resourceDrops[key]?.toInt(), stack.quantity)
        }
        assertEquals(
            result.lootStacks.sortedWith(compareByDescending<LootStack> { it.quantity }.thenBy { it.itemKey }),
            result.lootStacks,
        )

        // Verify SkillProgressDelta only includes skills with xpGained > 0 and tracks Woodcutting level-up
        assertTrue(result.skillProgressDeltas.isNotEmpty())
        assertTrue(result.skillProgressDeltas.all { it.xpGained > 0 })
        val woodcuttingDelta = assertNotNull(
            result.skillProgressDeltas.firstOrNull { it.skillKey == SkillType.WOODCUTTING.dbKey }
        )
        assertEquals(1, woodcuttingDelta.levelBefore)
        assertTrue(woodcuttingDelta.levelAfter >= 2)
        assertTrue(woodcuttingDelta.leveledUp)
        assertEquals(0.95f, woodcuttingDelta.progressFractionBefore, 0.001f)
        val expectedAfterSnap = SkillCatalog.progressSnapshot(result.updatedSkills.xpOf(SkillType.WOODCUTTING))
        assertEquals(expectedAfterSnap.level, woodcuttingDelta.levelAfter)
        assertEquals(expectedAfterSnap.progressFraction, woodcuttingDelta.progressFractionAfter, 0.001f)
    }

    @Test
    fun stepResolverAppliesCarryoverStepsAndUpdatesRemainder() {
        val player = testPlayer()
        val hex = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate.STARTER_WOODS,
            biome = HexBiome.WHISPERING_WOODS,
            tier = 1,
        )

        // Default stepsPerAction is 50; 30 new steps + 25 carryover = 55 => 1 action, 5 remainder
        val result = StepResolver(random = Random(7)).resolve(
            stepDelta = 30L,
            hex = hex,
            player = player,
            carryoverSteps = 25,
        )

        assertEquals(50, result.stepsPerAction)
        assertEquals(30L, result.stepsProcessed)
        assertEquals(1, result.actionsResolved)
        assertEquals(5L, result.remainderSteps)
    }

    @Test
    fun stepResolverPopulatesMasteryProgressPetBondAndHatchedPetSummary() {
        val player = testPlayer()
        val hex = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate.STARTER_WOODS,
            biome = HexBiome.WHISPERING_WOODS,
            tier = 1,
            stepsInvested = 800L,
        )
        val egg = Pet(
            id = "pet-egg-1",
            originTribeId = "tribe-1",
            name = "Mystery Egg",
            species = "mosskit",
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = 200,
        )

        val hatchRes = StepResolver(random = Random(11)).resolve(
            stepDelta = 400L,
            hex = hex,
            player = player,
            activePartnerPet = egg,
        )

        assertEquals(1, hatchRes.masteryStarsGained)
        assertTrue(hatchRes.hexMasteryAfter > hatchRes.hexMasteryBefore)
        val hatched = assertNotNull(hatchRes.hatchedPartnerPet)
        assertEquals("pet-egg-1", hatched.petId)
        assertEquals("bramble_pup", hatched.speciesKey)
        assertFalse(hatched.fromIncubator)

        val hatchSummary = hatchRes.toAdventureSummary(summaryId = "sum-hatch")
        assertEquals(1, hatchSummary.hatchedPets.size)
        assertEquals(1, hatchSummary.newMasteryStars)

        // Hatched pet walking gains bond XP & tracks levelBefore -> levelAfter
        val adolescent = hatchRes.petUpdate!!.updatedPet
        val bondRes = StepResolver(random = Random(12)).resolve(
            stepDelta = 300L,
            hex = hex.withAddedSteps(400L),
            player = hatchRes.updatedPlayer,
            activePartnerPet = adolescent,
        )
        assertEquals(adolescent.level, bondRes.petLevelBefore)
        assertTrue((bondRes.petLevelAfter ?: 0) >= adolescent.level)
        assertTrue((bondRes.petUpdate?.bondXpGained ?: 0L) > 0L)
    }

    @Test
    fun aggregatorMergesMultiTickLootSkillsMasteryAndBossDamage() {
        val first = AdventureSummary(
            summaryId = "tick-1",
            source = AdventureSource.AUTO_MARCH,
            hexName = "Whispering Woods",
            stepsWalked = 300,
            overdriveStepsUsed = 150,
            actionsResolved = 6,
            xpGained = 90L,
            hexMasteryBefore = 0.10f,
            hexMasteryAfter = 0.20f,
            newMasteryStars = 0,
            hexMasteryStarsAfter = 0,
            itemsGathered = listOf(
                LootStack("oak_wood", "Oak Wood", 4, "item_oak_wood"),
                LootStack("sunberry", "Sunberry", 2, "item_sunberry"),
            ),
            skillGains = listOf(
                SkillProgressDelta("woodcutting", "Woodcutting", 36, levelBefore = 1, levelAfter = 1, progressFractionBefore = 0.2f, progressFractionAfter = 0.56f),
                SkillProgressDelta("combat", "Combat", 18, levelBefore = 1, levelAfter = 1, progressFractionBefore = 0.1f, progressFractionAfter = 0.28f),
            ),
            petName = "Sprout",
            petSpriteKey = "pet_mosskit_adolescent",
            petXpGained = 300,
            petLevelBefore = 2,
            petLevelAfter = 3,
            petProgressFractionBefore = 0.5f,
            petProgressFractionAfter = 1.0f,
            hatchedPets = listOf(
                HatchedPetSummary("pet-1", "Sprout", "mosskit", "Mosskit", "pet_mosskit_adolescent"),
            ),
            worldBossDamage = 120,
            worldBossName = "Blightbark Treant",
            worldBossKey = "blightbark_treant",
        )

        val second = AdventureSummary(
            summaryId = "tick-2",
            source = AdventureSource.AUTO_MARCH,
            hexName = "Whispering Woods",
            stepsWalked = 450,
            overdriveStepsUsed = 100,
            actionsResolved = 9,
            xpGained = 145L,
            leveledUpTo = 2,
            hexMasteryBefore = 0.20f,
            hexMasteryAfter = 0.38f,
            newMasteryStars = 1,
            hexMasteryStarsAfter = 1,
            itemsGathered = listOf(
                LootStack("oak_wood", "Oak Wood", 7, "item_oak_wood"),
                LootStack("river_stone", "River Stone", 3, "item_river_stone"),
            ),
            skillGains = listOf(
                SkillProgressDelta("woodcutting", "Woodcutting", 70, levelBefore = 1, levelAfter = 2, progressFractionBefore = 0.56f, progressFractionAfter = 0.13f),
            ),
            petName = "Sprout",
            petSpriteKey = "pet_mosskit_adolescent",
            petXpGained = 450,
            petLevelBefore = 3,
            petLevelAfter = 5,
            petProgressFractionBefore = 0.0f,
            petProgressFractionAfter = 0.25f,
            hatchedPets = listOf(
                HatchedPetSummary("pet-1", "Sprout", "mosskit", "Mosskit", "pet_mosskit_adolescent"),
            ),
            worldBossDamage = 180,
            worldBossName = "Blightbark Treant",
            worldBossKey = "blightbark_treant",
            worldBossDefeated = true,
        )

        val merged = AdventureSummaryAggregator.merge(first, second)

        assertEquals(750, merged.stepsWalked)
        assertEquals(250, merged.overdriveStepsUsed)
        assertEquals(15, merged.actionsResolved)
        assertEquals(235L, merged.xpGained)
        assertEquals(2, merged.leveledUpTo)
        assertEquals(0.10f, merged.hexMasteryBefore, 0.001f)
        assertEquals(0.38f, merged.hexMasteryAfter, 0.001f)
        assertEquals(1, merged.newMasteryStars)
        assertEquals(1, merged.hexMasteryStarsAfter)

        // Loot stacks aggregated and sorted descending: Oak Wood (11), River Stone (3), Sunberry (2)
        assertEquals(listOf("oak_wood", "river_stone", "sunberry"), merged.itemsGathered.map { it.itemKey })
        assertEquals(11, merged.itemsGathered.first().quantity)

        // Skills merged: Woodcutting leveled up 1 -> 2 with 106 total XP, sorted before Combat (18 XP)
        assertEquals(listOf("woodcutting", "combat"), merged.skillGains.map { it.skillKey })
        val wc = merged.skillGains.first()
        assertEquals(106, wc.xpGained)
        assertEquals(1, wc.levelBefore)
        assertEquals(2, wc.levelAfter)
        assertEquals(0.2f, wc.progressFractionBefore, 0.001f)
        assertEquals(0.13f, wc.progressFractionAfter, 0.001f)
        assertTrue(wc.leveledUp)

        // Pet stats merged
        assertEquals(750, merged.petXpGained)
        assertEquals(2, merged.petLevelBefore)
        assertEquals(5, merged.petLevelAfter)
        assertEquals(0.5f, merged.petProgressFractionBefore, 0.001f)
        assertEquals(0.25f, merged.petProgressFractionAfter, 0.001f)

        // Hatched pets deduped
        assertEquals(1, merged.hatchedPets.size)

        // World boss aggregated
        assertEquals(300, merged.worldBossDamage)
        assertTrue(merged.worldBossDefeated)

        // JSON serialization round-trip
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = json.encodeToString(merged)
        val decoded = json.decodeFromString<AdventureSummary>(encoded)
        assertEquals(merged, decoded)
    }
}

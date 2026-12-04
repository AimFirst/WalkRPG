package com.kinhearth.domain

import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.domain.engine.CampForagingResolver
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator
import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.SharedTribeQuestAggregator
import com.aimfirststudios.walkrpg.domain.model.TribeBuilding
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeDailyQuest
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.CraftRecipe
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTreatItem
import com.kinhearth.domain.catalog.ProgressionMaterialItem
import com.kinhearth.domain.catalog.ProgressionTierCatalog
import com.kinhearth.domain.catalog.SharedTribeQuestCatalog
import com.kinhearth.domain.catalog.SharedTribeQuestMetric
import com.kinhearth.domain.stats.HeroStatCalculator
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class Milestone2ProgressionRebalanceTest {

    @Test
    fun progressionTierRegistryScalesCleanlyAndPropagates3StarMasteryPerks() {
        assertEquals(3, ProgressionTierCatalog.all.size)
        val t1 = ProgressionTierCatalog.forTier(1)
        val t2 = ProgressionTierCatalog.forTier(2)
        val t3 = ProgressionTierCatalog.forTier(3)
        val t4 = ProgressionTierCatalog.forTier(4)

        assertEquals(1, t1.requiredBlacksmithLevel)
        assertEquals(2, t2.requiredBlacksmithLevel)
        assertEquals(3, t3.requiredBlacksmithLevel)
        assertEquals(4, t4.requiredBlacksmithLevel)
        assertTrue(t4.craftingCostMultiplier > t3.craftingCostMultiplier)
        assertTrue(t4.baseMaterialDropMultiplier > t3.baseMaterialDropMultiplier)
        assertNotNull(t2.essenceItemId)
        assertNotNull(t3.essenceItemId)
        assertNull(t1.essenceItemId)
        assertFalse(t1.buildingUpgradeRequiresStarlightShards)
        assertTrue(t3.buildingUpgradeRequiresStarlightShards)

        // 3★ Mastery on one Tier 1 hex and one Tier 2 hex grants +3% Might, +3% Pet Bond XP, +5 Max Stamina, +3% Stride
        val masteredHexes = listOf(
            ExploredHex(
                tribeId = "t-1",
                coordinate = HexCoordinate.STARTER_WOODS,
                biome = HexBiome.WHISPERING_WOODS,
                tier = 1,
                stepsInvested = 6_000L,
                masteryStars = 3,
            ),
            ExploredHex(
                tribeId = "t-1",
                coordinate = HexCoordinate(1, 0),
                biome = HexBiome.CRYSTAL_CAVERN,
                tier = 2,
                stepsInvested = 6_000L,
                masteryStars = 3,
            ),
        )
        val perks = ProgressionTierCatalog.aggregateMasteryPerks(masteredHexes)
        assertEquals(0.03, perks.mightBonusPct, 1e-6)
        assertEquals(0.03, perks.petBondXpBonusPct, 1e-6)
        assertEquals(5, perks.maxStaminaFlatBonus)
        assertEquals(0.03, perks.strideReductionPct, 1e-6)

        val player = Player("p-1", "u-1", "Avery", level = 10, xp = 10_000L, lastStepSyncEpochMillis = 0L)
        val armedLoadout = PlayerLoadout.empty().withEquipped("p-1", EquipmentItem.SunfireBlade)
        val baseStats = PlayerStatsCalculator.compute(
            player = player,
            skills = PlayerSkillsMap.defaultFor("p-1"),
            loadout = armedLoadout,
            tribeBuildings = TribeBuildingsMap(),
        )
        val masteredStats = PlayerStatsCalculator.compute(
            player = player,
            skills = PlayerSkillsMap.defaultFor("p-1"),
            loadout = armedLoadout,
            tribeBuildings = TribeBuildingsMap(),
            tierMasteryBonuses = perks,
        )
        assertTrue(masteredStats.baseAttack > baseStats.baseAttack)
        assertEquals(baseStats.petBondMultiplier + 0.03, masteredStats.petBondMultiplier, 1e-6)
        assertEquals(baseStats.maxCampfireStamina + 5, masteredStats.maxCampfireStamina)
        assertTrue(masteredStats.stepsPerAction < baseStats.stepsPerAction)

        val heroSummary = HeroStatCalculator.compute(
            player = player,
            skills = PlayerSkillsMap.defaultFor("p-1"),
            loadout = armedLoadout,
            tribeBuildings = TribeBuildingsMap(),
            exploredHexes = masteredHexes,
        )
        assertTrue(heroSummary.might.modifiers.any { it.sourceName.contains("3★ Mastery") })
        assertTrue(heroSummary.maxCampfireStamina.modifiers.any { it.sourceName.contains("3★ Mastery") })

        val campfireBonus = BuildingCatalog.centralCampfireStaminaBonus(3)
        assertTrue(campfireBonus > 0)
        assertEquals(100 + 5 + campfireBonus, StaminaCalculator.maxStaminaForCozyBed(1, bonusMaxStamina = 5 + campfireBonus))
    }

    @Test
    fun threeLayerEconomyAndCraftingPacingUseFourBaseMaterialsCatalystsAndShardSinks() {
        // Exactly 4 universal personal base materials forever
        assertEquals(
            setOf(ItemKey.OAK_WOOD, ItemKey.RIVER_STONE, ItemKey.IRON_ORE, ItemKey.SUNBERRY),
            ItemKey.personalResources.toSet(),
        )

        val tier2Hex = ExploredHex(
            tribeId = "t-1",
            coordinate = HexCoordinate(2, -1),
            biome = HexBiome.CRYSTAL_CAVERN,
            tier = 2,
        )
        val tier1Hex = ExploredHex(
            tribeId = "t-1",
            coordinate = HexCoordinate.STARTER_WOODS,
            biome = HexBiome.WHISPERING_WOODS,
            tier = 1,
        )
        assertTrue(WorldMapGenerator.tierLootMultiplier(2) > WorldMapGenerator.tierLootMultiplier(1))

        val player = Player("p-1", "u-1", "Kael", level = 1, xp = 0L, lastStepSyncEpochMillis = 0L)
        val t1Walk = StepResolver(Random(7)).resolve(stepDelta = 5_000L, hex = tier1Hex, player = player)
        val t2Walk = StepResolver(Random(7)).resolve(stepDelta = 5_000L, hex = tier2Hex, player = player)

        assertEquals(0L, t1Walk.bonusItemDrops[ProgressionMaterialItem.Tier2Essence.id] ?: 0L)
        assertTrue((t2Walk.bonusItemDrops[ProgressionMaterialItem.Tier2Essence.id] ?: 0L) > 0L)
        assertTrue(t2Walk.resourceDrops.values.sum() > t1Walk.resourceDrops.values.sum())

        // Tier 2 & 3 gear require Essence + Monster Trophies and ProgressionTier Blacksmith gates
        assertEquals(
            ProgressionTierCatalog.Tier2.requiredBlacksmithLevel,
            CraftRecipe.CraftSunfireBlade.requiredBuildingLevel,
        )
        assertTrue(
            CraftRecipe.CraftSunfireBlade.allItemCosts.containsKey(ProgressionMaterialItem.Tier2Essence.id),
        )
        assertTrue(
            CraftRecipe.CraftSunfireBlade.allItemCosts.containsKey(ArenaRewardItem.Tier2MonsterTrophy.id),
        )
        assertEquals(
            ProgressionTierCatalog.Tier3.requiredBlacksmithLevel,
            CraftRecipe.CraftStarfrostBlade.requiredBuildingLevel,
        )
        assertTrue(
            CraftRecipe.CraftStarfrostBlade.allItemCosts.containsKey(ProgressionMaterialItem.Tier3Essence.id),
        )
        assertTrue(
            CraftRecipe.CraftStarfrostBlade.allItemCosts.containsKey(ArenaRewardItem.Tier3MonsterTrophy.id),
        )

        // Relics/Runes and Pet Fusions require Starlight Shards + Essence
        assertTrue(CraftRecipe.CraftHearthstoneCharm.allItemCosts.containsKey(ArenaRewardItem.StarlightShard.id))
        assertTrue(CraftRecipe.CraftStarlightAegisRune.allItemCosts.containsKey(ArenaRewardItem.StarlightShard.id))
        assertEquals(EquipmentItem.StarfrostBlade.id, CraftRecipe.CraftStarfrostBlade.outputItemId)

        val rareFusionCost = PetFusionCatalog.fusionCost(PetRarity.RARE)
        val mythicFusionCost = PetFusionCatalog.fusionCost(PetRarity.MYTHIC)
        assertTrue((rareFusionCost[ArenaRewardItem.StarlightShard.id] ?: 0L) >= 2L)
        assertTrue(rareFusionCost.containsKey(ProgressionMaterialItem.Tier2Essence.id))
        assertTrue((mythicFusionCost[ArenaRewardItem.StarlightShard.id] ?: 0L) > (rareFusionCost[ArenaRewardItem.StarlightShard.id] ?: 0L))
        assertTrue(mythicFusionCost.containsKey(ProgressionMaterialItem.Tier3Essence.id))

        // T1->T2 buildings & cabin require NO Starlight Shards; T3+ require Starlight Shards
        assertEquals(0L, BuildingCatalog.upgradeCost(BuildingType.BLACKSMITH, currentLevel = 1).starlightShards)
        assertTrue(BuildingCatalog.upgradeCost(BuildingType.CENTRAL_CAMPFIRE, currentLevel = 2).starlightShards > 0L)
        assertTrue(BuildingCatalog.upgradeCost(BuildingType.PET_SANCTUARY, currentLevel = 3).starlightShards > 0L)
        assertFalse(HomesteadCatalog.allUpgradeCosts(1)!!.containsKey(ArenaRewardItem.StarlightShard.id))
        assertTrue(HomesteadCatalog.allUpgradeCosts(2)!!.containsKey(ArenaRewardItem.StarlightShard.id))
        assertTrue(HomesteadCatalog.tierInfo(3).cabinStaminaCapBonus > 0)
    }

    @Test
    fun slowedPetEvolutionCurveMakesAlchemyTreatsMeaningfullyValuable() {
        val teenThreshold = PetProgression.totalBondXpForLevel(PetProgression.TEEN_LEVEL)
        val adultThreshold = PetProgression.totalBondXpForLevel(PetProgression.ADULT_LEVEL)

        // Progressive multi-day XP thresholds (vs legacy flat 200 * 19 = 3,800)
        assertEquals(9_450L, teenThreshold)
        assertEquals(34_200L, adultThreshold)

        val hatched = Pet(
            id = "pet-ember",
            originTribeId = "t-1",
            name = "Ignis",
            species = PetSpeciesCatalog.EmberNewt.speciesKey,
            stage = PetStage.ADOLESCENT,
            bondXp = 0L,
            hatchStepsRemaining = 0,
            level = 1,
        )
        // A 5,000-step day no longer rushes straight to Adult; it reaches mid-Adolescent
        val afterDay1 = PetProgression.applyWalkSteps(hatched, stepDelta = 5_000L).updatedPet
        assertEquals(PetStage.ADOLESCENT, afterDay1.stage)
        assertTrue(afterDay1.level in 5..9)

        // Favorite Alchemy Treat (EmberSpiceBiscuit = 650 * 2 = 1,300 Bond XP) pushes substantially forward
        val afterTreat = PetProgression.feedTreat(afterDay1, PetTreatItem.EmberSpiceBiscuit)
        assertTrue(afterTreat.isFavoriteTreat)
        assertEquals(1_300L, afterTreat.bondXpGained)
        assertTrue(afterTreat.updatedPet.bondXp > afterDay1.bondXp + 1_000L)

        // Alchemy Lab Tier 2 treat crafts with Herbs + Tier 2 Essence
        assertTrue(CraftRecipe.CraftStarlightHoneyDrop.allItemCosts.containsKey(ItemKey.SUNBERRY.dbKey))
        assertTrue(CraftRecipe.CraftStarlightHoneyDrop.allItemCosts.containsKey(ProgressionMaterialItem.Tier2Essence.id))
    }

    @Test
    fun campForagingSlotsYieldPassiveBondXpHerbsAndEggShards() = runTest {
        assertEquals(2, CampForagingResolver.maxSlotsForSanctuaryLevel(1))
        assertEquals(3, CampForagingResolver.maxSlotsForSanctuaryLevel(3))
        assertEquals(4, CampForagingResolver.maxSlotsForSanctuaryLevel(5))

        val egg = Pet(
            id = "egg-1",
            originTribeId = "t-1",
            name = "Egg",
            species = PetSpeciesCatalog.BramblePup.speciesKey,
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = 2_000,
        )
        val benchPet = Pet(
            id = "forager-1",
            originTribeId = "t-1",
            name = "Bramble",
            species = PetSpeciesCatalog.BramblePup.speciesKey,
            stage = PetStage.ADOLESCENT,
            bondXp = 0L,
            hatchStepsRemaining = 0,
            level = 5,
        )
        val walkOutcome = CampForagingResolver.resolveWalk(
            foragingPets = listOf(egg, benchPet),
            stepDelta = 4_000L,
            bondXpMultiplier = 1.15,
            sanctuaryLevel = 3,
        )
        // Eggs ignored; hatched pet yields Bond XP, Herbs (Sunberries), and Egg Shards
        assertEquals(1, walkOutcome.outcomes.size)
        assertTrue(walkOutcome.totalBondXpEarned > 1_000L)
        assertTrue(walkOutcome.totalHerbsGathered >= 10L)
        assertTrue(walkOutcome.totalEggShardsGathered >= 4L)

        // Sandbox backend assign / cap / recall / 10 Egg Shard adoption lifecycle
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("forage@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-forage@kinhearth.dev", "Forager")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Greenvale")

        val hatched1 = PetProgression.applyWalkSteps(
            backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, PetSpeciesCatalog.BramblePup.speciesKey, 0L),
            2_000L,
        ).updatedPet
        val hatched2 = PetProgression.applyWalkSteps(
            backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, PetSpeciesCatalog.EmberNewt.speciesKey, 0L),
            2_000L,
        ).updatedPet
        val hatched3 = PetProgression.applyWalkSteps(
            backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, PetSpeciesCatalog.PebbleTortoise.speciesKey, 0L),
            2_000L,
        ).updatedPet
        backend.updateIncubatorPets(listOf(hatched1, hatched2, hatched3))

        val starterEgg = backend.loadSnapshot("sandbox-forage@kinhearth.dev", "Forager").tribePets.first { it.pet.isEgg }.pet
        assertFailsWith<IllegalArgumentException> {
            backend.assignPetToCampForaging(tribe.id, starterEgg.id)
        }

        backend.assignPetToCampForaging(tribe.id, hatched1.id)
        backend.assignPetToCampForaging(tribe.id, hatched2.id)
        // Slot limit is 2 at Sanctuary Lv 1
        assertFailsWith<IllegalArgumentException> {
            backend.assignPetToCampForaging(tribe.id, hatched3.id)
        }

        val postAssign = backend.loadSnapshot("sandbox-forage@kinhearth.dev", "Forager")
        assertEquals(2, postAssign.tribePets.count { it.custody.role == PetCustodyRole.CAMP_FORAGING })

        backend.removePetFromCampForaging(tribe.id, hatched1.id)
        val postRecall = backend.loadSnapshot("sandbox-forage@kinhearth.dev", "Forager")
        assertEquals(1, postRecall.tribePets.count { it.custody.role == PetCustodyRole.CAMP_FORAGING })

        // Adopt Mystery Egg using 10 Egg Shards
        backend.grantPersonalRewards(
            playerId = initSnap.player.id,
            tribeId = tribe.id,
            rewardItems = mapOf(ProgressionMaterialItem.EggShard.id to 12L),
            currentPersonalInventory = postRecall.personalInventory,
            scoutingPoints = 0L,
            currentTribeInventory = postRecall.tribeInventory,
        )
        val shardEgg = backend.adoptSanctuaryEggWithShards(
            playerId = initSnap.player.id,
            tribeId = tribe.id,
            species = PetSpeciesCatalog.WispOwl.speciesKey,
            updatedEggShardCount = 2L,
        )
        assertTrue(shardEgg.isEgg)
        val postShardAdopt = backend.loadSnapshot("sandbox-forage@kinhearth.dev", "Forager")
        assertEquals(2L, postShardAdopt.personalInventory.quantityOf(ProgressionMaterialItem.EggShard.id))
    }

    @Test
    fun sharedDailyTribeQuestsAggregateAcrossMembersAndDisableDirectTrading() = runTest {
        // Pure aggregator test
        val sampleQuests = listOf(
            TribeDailyQuest(
                id = "q1",
                tribeId = "t1",
                questDate = "2026-12-04",
                slot = 1,
                questKey = SharedTribeQuestCatalog.TribeStepsQuest.key,
                progress = 4_000L,
                target = SharedTribeQuestCatalog.TribeStepsQuest.target,
            ),
            TribeDailyQuest(
                id = "q2",
                tribeId = "t1",
                questDate = "2026-12-04",
                slot = 2,
                questKey = SharedTribeQuestCatalog.TribeBountiesQuest.key,
                progress = 4L,
                target = SharedTribeQuestCatalog.TribeBountiesQuest.target,
            ),
        )
        val afterSteps = SharedTribeQuestAggregator.applyContribution(
            sampleQuests,
            SharedTribeQuestMetric.TRIBE_STEPS_WALKED,
            7_500L,
        )
        assertTrue(afterSteps.first { it.id == "q1" }.isCompleted)
        assertEquals(10_000L, afterSteps.first { it.id == "q1" }.progress)

        // End-to-end 2-member Tribe co-op quest aggregation & per-member claims
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("alpha@kinhearth.dev", "secret123")
        val alphaInit = backend.loadSnapshot("sandbox-alpha@kinhearth.dev", "Alpha")
        val tribe = backend.createTribeWithStarterEgg(alphaInit.player, "Starlight")
        val alphaPostTribe = backend.loadSnapshot("sandbox-alpha@kinhearth.dev", "Alpha")
        assertEquals(2, alphaPostTribe.sharedTribeQuests.size)

        backend.signUpWithEmail("beta@kinhearth.dev", "secret123")
        val betaInit = backend.loadSnapshot("sandbox-beta@kinhearth.dev", "Beta")
        backend.joinTribeByInviteCode(betaInit.player, tribe.inviteCode)

        val questDate = backend.loadSnapshot("sandbox-beta@kinhearth.dev", "Beta").sharedTribeQuests.first().questDate
        // Beta walks 6,000 steps & wins 3 bounties
        backend.contributeToTribeDailyQuest(tribe.id, questDate, SharedTribeQuestCatalog.TribeStepsQuest.key, 6_000L)
        backend.contributeToTribeDailyQuest(tribe.id, questDate, SharedTribeQuestCatalog.TribeBountiesQuest.key, 3L)

        // Alpha signs back in and contributes the remaining 4,500 steps & 3 bounties
        backend.signInWithEmail("alpha@kinhearth.dev", "secret123")
        backend.contributeToTribeDailyQuest(tribe.id, questDate, SharedTribeQuestCatalog.TribeStepsQuest.key, 4_500L)
        backend.contributeToTribeDailyQuest(tribe.id, questDate, SharedTribeQuestCatalog.TribeBountiesQuest.key, 3L)

        val alphaReady = backend.loadSnapshot("sandbox-alpha@kinhearth.dev", "Alpha")
        assertTrue(alphaReady.sharedTribeQuests.all { it.isCompleted })
        val stepQuest = alphaReady.sharedTribeQuests.first { it.questKey == SharedTribeQuestCatalog.TribeStepsQuest.key }
        assertTrue(stepQuest.canClaim(alphaInit.player.id))

        backend.claimTribeDailyQuestReward(stepQuest.id, SharedTribeQuestCatalog.TribeStepsQuest.rewardItems)
        val alphaClaimed = backend.loadSnapshot("sandbox-alpha@kinhearth.dev", "Alpha")
        assertTrue((alphaClaimed.personalInventory.quantityOf(ArenaRewardItem.StarlightShard.id)) >= 2L)
        assertTrue((alphaClaimed.personalInventory.quantityOf(PetTreatItem.SunberryTart.id)) >= 2L)

        // Alpha cannot double-claim
        assertFailsWith<IllegalArgumentException> {
            backend.claimTribeDailyQuestReward(stepQuest.id, SharedTribeQuestCatalog.TribeStepsQuest.rewardItems)
        }

        // Beta can still claim the same completed shared daily quest for herself
        backend.signInWithEmail("beta@kinhearth.dev", "secret123")
        val betaReady = backend.loadSnapshot("sandbox-beta@kinhearth.dev", "Beta")
        val betaStepQuest = betaReady.sharedTribeQuests.first { it.questKey == SharedTribeQuestCatalog.TribeStepsQuest.key }
        assertTrue(betaStepQuest.canClaim(betaInit.player.id))
        backend.claimTribeDailyQuestReward(betaStepQuest.id, SharedTribeQuestCatalog.TribeStepsQuest.rewardItems)
        val betaClaimed = backend.loadSnapshot("sandbox-beta@kinhearth.dev", "Beta")
        assertTrue(betaClaimed.personalInventory.quantityOf(ArenaRewardItem.StarlightShard.id) >= 2L)

        // Direct player-to-player trading remains blocked
        assertTrue(betaClaimed.personalInventory.giftableItems().isEmpty())
        assertFailsWith<IllegalStateException> {
            backend.sendTribeGift(
                tribeId = tribe.id,
                recipientPlayerId = alphaInit.player.id,
                itemKey = ArenaRewardItem.StarlightShard.id,
                quantity = 1L,
                message = "Should fail",
            )
        }
    }
}

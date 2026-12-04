package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.ProgressionCounters
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.ui.components.SmartBannerActionTarget
import com.aimfirststudios.walkrpg.ui.components.SmartHomeBannerResolver
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.AchievementTier
import com.kinhearth.domain.catalog.CraftRecipe
import com.kinhearth.domain.catalog.CraftingCalculator
import com.kinhearth.domain.catalog.CraftingStation
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.DailyChallengeSlot
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.HomesteadFurnitureType
import com.kinhearth.domain.catalog.OnboardingCatalog
import com.kinhearth.domain.catalog.OnboardingObjectiveType
import com.kinhearth.domain.catalog.OnboardingReward
import com.kinhearth.domain.catalog.PetTreatItem
import com.kinhearth.domain.catalog.RecipeCategory
import com.kinhearth.domain.combat.ArenaMode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ProgressionOverhaulTest {

    @Test
    fun trailblazersPathLinear10StepChainAdvancesAndGrantsStarterRewards() {
        val playerId = "player-1"
        val tribeId = "tribe-1"
        var onboarding = PlayerOnboardingProgress(playerId = playerId)
        var counters = ProgressionCounters()
        var unlocked = emptyList<UnlockedAchievement>()

        val eventsInOrder = listOf(
            // Step 1 partial then complete (500 steps in Whispering Woods)
            GameEvent.StepsResolved(stepsWalked = 250L, biome = HexBiome.WHISPERING_WOODS, monstersDefeated = 0),
            GameEvent.StepsResolved(stepsWalked = 250L, biome = HexBiome.WHISPERING_WOODS, monstersDefeated = 1),
            // Step 2: Equip starter pet
            GameEvent.PartnerPetEquipped("pet-1"),
            // Step 3: Hatch an egg
            GameEvent.EggHatched("pet-1", "bramble_pup"),
            // Step 4: Craft gear at the Forge (Blacksmith)
            GameEvent.ItemCrafted(
                recipeId = CraftRecipe.CraftOakClub.id,
                station = CraftingStation.BLACKSMITH,
                category = RecipeCategory.WEAPON,
                outputQuantity = 1L,
            ),
            // Step 5: Donate to Tribe Storehouse
            GameEvent.ResourceDonated(ItemKey.OAK_WOOD, 10L),
            // Step 6: Dispel a Mist Hex
            GameEvent.HexUnlocked(HexCoordinate(1, 0), HexBiome.MOSSY_QUARRY, 2),
            // Step 7: Send a pet on an Expedition
            GameEvent.ExpeditionDispatched("pet-1", HexCoordinate.STARTER_WOODS),
            // Step 8: Feed a pet its favorite treat (must ignore non-favorite first)
            GameEvent.PetTreatFed("pet-1", PetTreatItem.RawSunberry.id, isFavoriteTreat = false),
            GameEvent.PetTreatFed("pet-1", PetTreatItem.SunberryTart.id, isFavoriteTreat = true),
            // Step 9: Deal 100+ World Boss damage
            GameEvent.WorldBossDamaged("boss-1", 150L, bossDefeatedNow = false),
            // Step 10: Fuse two Adult pets
            GameEvent.PetsFused("magma_drake", isNewCodexDiscovery = true),
        )

        val completedIndices = mutableListOf<Int>()
        for (event in eventsInOrder) {
            val res = ProgressionTracker.processEvent(
                playerId = playerId,
                tribeId = tribeId,
                currentOnboarding = onboarding,
                currentDailyChallenges = emptyList(),
                currentUnlockedAchievements = unlocked,
                currentCounters = counters,
                event = event,
                nowEpochMillis = 1_000L,
            )
            onboarding = res.updatedOnboarding
            unlocked = res.updatedUnlockedAchievements
            counters = res.updatedCounters
            res.completedOnboardingSteps.forEach { completedIndices += it.stepIndex }
        }

        assertEquals((1..10).toList(), completedIndices)
        assertTrue(onboarding.completed)
        assertEquals(OnboardingCatalog.TOTAL_STEPS, onboarding.currentStepIndex)
    }

    @Test
    fun dailyChallengesGenerateDeterministicallyAndUnlockSupplyChestAt3Of3() = runTest {
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("scout@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-scout@kinhearth.dev", "Scout")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Dawnwatch")
        val snap = backend.loadSnapshot("sandbox-scout@kinhearth.dev", "Scout")

        assertEquals(3, snap.dailyChallenges.size)
        assertEquals(
            listOf(DailyChallengeSlot.WALKING, DailyChallengeSlot.CRAFTING_PET_CARE, DailyChallengeSlot.TRIBE_COOP),
            snap.dailyChallenges.map { it.slot },
        )
        assertFalse(snap.dailyChestClaimedToday)

        // Cannot claim chest before completing all 3
        assertFailsWith<IllegalArgumentException> {
            backend.claimDailySupplyChest(
                playerId = snap.player.id,
                tribeId = tribe.id,
                challengeDate = snap.currentChallengeDate,
                rewardItems = DailyChallengeCatalog.supplyChestReward.items,
                currentPersonalInventory = snap.personalInventory,
                scoutingPoints = DailyChallengeCatalog.supplyChestReward.scoutingPoints,
                currentTribeInventory = snap.tribeInventory,
            )
        }

        // Complete all 3 daily challenges manually and persist
        val completed = snap.dailyChallenges.map { it.copy(progress = it.target) }
        backend.upsertDailyChallenges(completed)

        val readySnap = backend.loadSnapshot("sandbox-scout@kinhearth.dev", "Scout")
        assertTrue(readySnap.dailyChallenges.all { it.isCompleted })

        // Claim first challenge reward and the 3/3 Daily Supply Chest
        val slot1 = readySnap.dailyChallenges.first()
        val slot1Def = assertNotNull(DailyChallengeCatalog.byKey(slot1.challengeKey))
        backend.claimDailyChallengeReward(
            playerId = readySnap.player.id,
            challengeId = slot1.id,
            rewardItemId = slot1Def.rewardItemId,
            updatedItemQuantity = readySnap.personalInventory.quantityOf(slot1Def.rewardItemId) + slot1Def.rewardQuantity,
        )

        backend.claimDailySupplyChest(
            playerId = readySnap.player.id,
            tribeId = tribe.id,
            challengeDate = readySnap.currentChallengeDate,
            rewardItems = DailyChallengeCatalog.supplyChestReward.items,
            currentPersonalInventory = readySnap.personalInventory,
            scoutingPoints = DailyChallengeCatalog.supplyChestReward.scoutingPoints,
            currentTribeInventory = readySnap.tribeInventory,
        )

        val afterChest = backend.loadSnapshot("sandbox-scout@kinhearth.dev", "Scout")
        assertTrue(afterChest.dailyChestClaimedToday)
        assertEquals(2L, afterChest.personalInventory.quantityOf(PetTreatItem.AmberNectarTreat.id))
        assertEquals(1L, afterChest.personalInventory.quantityOf(PetTreatItem.StarlightHoneyDrop.id))
        assertEquals(500L, afterChest.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS))
    }

    @Test
    fun multiTierAchievementsAwardPointsAndApplyPermanentStatBonuses() {
        val playerId = "player-1"
        val tribeId = "tribe-1"
        val result = ProgressionTracker.processEvents(
            playerId = playerId,
            tribeId = tribeId,
            currentOnboarding = PlayerOnboardingProgress(playerId = playerId, completed = true),
            currentDailyChallenges = emptyList(),
            currentUnlockedAchievements = emptyList(),
            currentCounters = ProgressionCounters(),
            events = listOf(
                GameEvent.StepsResolved(stepsWalked = 5_500L, biome = HexBiome.WHISPERING_WOODS, monstersDefeated = 6),
                GameEvent.EggHatched("pet-1", "bramble_pup"),
                GameEvent.ItemCrafted("oak_club", CraftingStation.BLACKSMITH, RecipeCategory.WEAPON, 1L),
                GameEvent.HexUnlocked(HexCoordinate(1, 0), HexBiome.MOSSY_QUARRY, 2),
                GameEvent.HexUnlocked(HexCoordinate(0, 1), HexBiome.MISTY_BOG, 2),
                GameEvent.HexUnlocked(HexCoordinate(-1, 1), HexBiome.MOSSY_QUARRY, 3),
                GameEvent.HexUnlocked(HexCoordinate(-1, 0), HexBiome.WHISPERING_WOODS, 1),
                GameEvent.WorldBossDamaged("boss-1", 500L, bossDefeatedNow = true),
                GameEvent.PetsFused("magma_drake", isNewCodexDiscovery = true),
            ),
        )

        // Expected unlocks:
        // Trailblazer Bronze (1k) & Silver (5k) = 2
        // Monster Hunter Bronze (5) = 1
        // Beast Whisperer Bronze (1) = 1
        // Master Artisan Bronze (1) = 1
        // Cartographers Bronze (4) = 1
        // Titanslayers Bronze (1) = 1
        // Codex Scholars Bronze (1) = 1
        assertEquals(8, result.achievementPointsEarned)
        assertEquals(8, result.newlyUnlockedAchievements.size)

        val bonuses = AchievementCatalog.aggregateBonuses(result.updatedUnlockedAchievements)
        assertEquals(0.04, bonuses.resourceYieldBonusPct, 1e-6)
        assertEquals(0.01, bonuses.rareEggChanceBonusPct, 1e-6)
        assertEquals(0.02, bonuses.craftDurationReductionPct, 1e-6)
        assertEquals(0.03, bonuses.combatAttackBonusPct, 1e-6)
        assertEquals(0.03, bonuses.scoutingGainBonusPct, 1e-6)
        assertEquals(0.04, bonuses.worldBossDamageBonusPct, 1e-6)
        assertEquals(0.03, bonuses.petBondXpBonusPct, 1e-6)

        val homestead = PlayerHomestead(
            playerId = playerId,
            achievementPoints = result.achievementPointsEarned,
            cozyBedLevel = 3,
            alchemistShelfLevel = 3,
            explorersDeskLevel = 3,
            petCushionLevel = 3,
        )
        val perks = HomesteadCatalog.computePerkBonuses(homestead)
        assertEquals(50, perks.maxCampfireStaminaBonus)
        assertEquals(0.10, perks.alchemyCraftSpeedReductionPct, 1e-6)
        assertEquals(0.16, perks.alchemyTreatBonusPct, 1e-6)
        assertEquals(0.12, perks.scoutingGainBonusPct, 1e-6)
        assertEquals(45L, perks.passivePartnerBondXpPerSync)

        val player = Player(playerId, "user-1", "Kael", level = 1, xp = 0L, lastStepSyncEpochMillis = 0L)
        val stats = PlayerStatsCalculator.compute(
            player = player,
            skills = PlayerSkillsMap.defaultFor(playerId),
            loadout = PlayerLoadout.empty(),
            tribeBuildings = TribeBuildingsMap(),
            achievementBonuses = bonuses,
            homesteadPerks = perks,
        )
        assertEquals(1.04, stats.woodYieldMultiplier, 1e-6)
        assertEquals(150, stats.maxCampfireStamina)
        assertEquals(1.15, stats.scoutingGainMultiplier, 1e-6)
        assertEquals(45L, stats.passivePartnerBondXpPerSync)

        // Crafting duration reduction includes both achievement (-2%) and Alchemist's Shelf (-10%)
        val baseAlchemyDuration = CraftRecipe.CraftSunberryTart.baseDurationSeconds
        val reducedDuration = CraftingCalculator.effectiveDurationSeconds(
            recipe = CraftRecipe.CraftSunberryTart,
            craftingSkillLevel = 1,
            stationBuildingLevel = 1,
            achievementCraftReductionPct = bonuses.craftDurationReductionPct,
            homesteadAlchemyReductionPct = perks.alchemyCraftSpeedReductionPct,
        )
        assertTrue(reducedDuration < baseAlchemyDuration)

        // StepResolver applies Pet Cushion passive Bond XP and Explorer's Desk scouting boost
        val partner = Pet(
            id = "pet-1",
            originTribeId = tribeId,
            name = "Bramble",
            species = "bramble_pup",
            stage = PetStage.ADOLESCENT,
            bondXp = 0L,
            hatchStepsRemaining = 0,
        )
        val stepResult = StepResolver(random = Random(42)).resolve(
            stepDelta = 1_000L,
            hex = ExploredHex(tribeId, HexCoordinate.STARTER_WOODS, HexBiome.WHISPERING_WOODS, tier = 1),
            player = player,
            activePartnerPet = partner,
            achievementBonuses = bonuses,
            homesteadPerks = perks,
        )
        assertEquals(1_150L, stepResult.scoutingPointsEarned)
        assertEquals(45L, stepResult.homesteadPassiveBondXp)
        assertTrue((stepResult.petUpdate?.bondXpGained ?: 0L) >= 1_045L)
    }

    @Test
    fun furnitureUpgradeRejectsInsufficientPointsAndRespectsMaxLevel5() = runTest {
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("h@kinhearth.dev", "secret123")
        val snap = backend.loadSnapshot("sandbox-h@kinhearth.dev", "Hearth")

        assertFailsWith<IllegalArgumentException> {
            backend.upgradeHomesteadFurniture(snap.player.id, HomesteadFurnitureType.ALCHEMIST_SHELF, 1)
        }

        // Grant enough points for Lv 1->2 (1), 2->3 (2), 3->4 (3), 4->5 (4) = 10 AP
        backend.upsertPlayerHomestead(PlayerHomestead(playerId = snap.player.id, achievementPoints = 12))
        for (expectedLevel in 2..5) {
            val cost = expectedLevel - 1
            val newLv = backend.upgradeHomesteadFurniture(
                playerId = snap.player.id,
                furnitureType = HomesteadFurnitureType.ALCHEMIST_SHELF,
                pointCost = cost,
            )
            assertEquals(expectedLevel, newLv)
        }

        assertFailsWith<IllegalArgumentException> {
            backend.upgradeHomesteadFurniture(snap.player.id, HomesteadFurnitureType.ALCHEMIST_SHELF, 5)
        }
    }

    @Test
    fun smartHomeBannerPrioritizesDailyChestOverCraftAndOnboarding() {
        val readyChallenges = listOf(
            PlayerDailyChallenge("1", "p1", "2026-11-29", DailyChallengeSlot.WALKING, "walk_2000_steps", 2000L, 2000L),
            PlayerDailyChallenge("2", "p1", "2026-11-29", DailyChallengeSlot.CRAFTING_PET_CARE, "craft_1_item", 1L, 1L),
            PlayerDailyChallenge("3", "p1", "2026-11-29", DailyChallengeSlot.TRIBE_COOP, "donate_30_materials", 30L, 30L),
        )
        val readyCraft = listOf(
            CraftingJob("j1", "p1", CraftRecipe.CraftOakClub.id, 0L, 500L, claimed = false),
        )
        val banner1 = SmartHomeBannerResolver.resolve(
            onboardingProgress = PlayerOnboardingProgress("p1", currentStepIndex = 2),
            dailyChallenges = readyChallenges,
            dailyChestClaimedToday = false,
            activeCraftingJobs = readyCraft,
            tribePets = emptyList(),
            activeExpeditions = emptyList(),
            nowEpochMillis = 1_000L,
        )
        assertEquals(SmartBannerActionTarget.QUESTS_DAILY, banner1?.target)

        // After chest & dailies are claimed, ready craft takes priority over onboarding
        val banner2 = SmartHomeBannerResolver.resolve(
            onboardingProgress = PlayerOnboardingProgress("p1", currentStepIndex = 4),
            dailyChallenges = readyChallenges.map { it.copy(claimed = true) },
            dailyChestClaimedToday = true,
            activeCraftingJobs = readyCraft,
            tribePets = emptyList(),
            activeExpeditions = emptyList(),
            nowEpochMillis = 1_000L,
        )
        assertEquals(SmartBannerActionTarget.HERO_FORGE, banner2?.target)

        // When no urgent claims exist, Trailblazer's Path step is surfaced
        val banner3 = SmartHomeBannerResolver.resolve(
            onboardingProgress = PlayerOnboardingProgress("p1", currentStepIndex = 4, stepProgress = 0L),
            dailyChallenges = listOf(readyChallenges.first().copy(progress = 100L)),
            dailyChestClaimedToday = false,
            activeCraftingJobs = emptyList(),
            tribePets = emptyList(),
            activeExpeditions = emptyList(),
            nowEpochMillis = 1_000L,
        )
        assertEquals(SmartBannerActionTarget.HERO_FORGE, banner3?.target)
        assertTrue(banner3?.eyebrow?.contains("STEP 4/10") == true)
    }

    @Test
    fun arenaSkirmishCompletedIncrementsMonstersDefeatedDailyAndMonsterHunterAchievement() {
        val playerId = "player-arena-1"
        val defeatChallenge = PlayerDailyChallenge(
            id = "dc-defeat-6",
            playerId = playerId,
            challengeDate = "2026-12-04",
            slot = DailyChallengeSlot.WALKING,
            challengeKey = "defeat_6_monsters",
            progress = 0L,
            target = 6L,
        )

        val events = (1..5).map {
            GameEvent.ArenaSkirmishCompleted(
                mode = ArenaMode.BOUNTY,
                victory = true,
                damageDealt = 100L,
            )
        } + GameEvent.ArenaSkirmishCompleted(
            mode = ArenaMode.APEX_WARDEN,
            victory = false,
            damageDealt = 90L,
        )

        val result = ProgressionTracker.processEvents(
            playerId = playerId,
            tribeId = "tribe-1",
            currentOnboarding = PlayerOnboardingProgress(playerId = playerId, completed = true),
            currentDailyChallenges = listOf(defeatChallenge),
            currentUnlockedAchievements = emptyList(),
            currentCounters = ProgressionCounters(),
            events = events,
            nowEpochMillis = 10_000L,
        )

        assertEquals(5L, result.updatedCounters.monstersDefeated)
        assertEquals(5L, result.updatedDailyChallenges.first().progress)
        assertTrue(
            result.newlyUnlockedAchievements.any {
                it.achievementKey == "monster_hunter" && it.tier == AchievementTier.BRONZE
            },
            "Expected Monster Hunter Bronze to unlock at 5 Arena victories",
        )
    }
}
